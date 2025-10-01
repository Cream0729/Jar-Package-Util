import javax.swing.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

public class Execute {
    private static Process currentProcess;
    private static Thread workerThread;
    private static final ReentrantLock processLock = new ReentrantLock();
    private static final AtomicBoolean isRunning = new AtomicBoolean(false);
    
    /**
     * 执行jpackage命令的线程方法
     */
    public static int run(List<String> command, File jdkPath, Map<String, String> parameters) {
        if (isRunning.get()) {
            ParamAndLog.log("[-ERO-] 打包正在进行中，请先取消当前任务", true);
            return -3;
        }
        
        processLock.lock();
        try {
            if (isRunning.get()) {
                return -3;
            }
            isRunning.set(true);
        } finally {
            processLock.unlock();
        }
        
        // 构建完整命令
        List<String> fullCommand = new ArrayList<>();
        fullCommand.add(jdkPath.getAbsolutePath());
        parameters.forEach((k, v) -> {
            fullCommand.add(k);
            fullCommand.add(v);
        });
        
        ParamAndLog.log("[-SYS-] 即将执行命令: ");
        ParamAndLog.log(String.join(" ", fullCommand));
        
        // 创建并启动工作线程
        workerThread = new Thread(() -> {
            try {
                ProcessBuilder pb = new ProcessBuilder(fullCommand);
                pb.redirectErrorStream(true);
                
                processLock.lock();
                try {
                    currentProcess = pb.start();
                } finally {
                    processLock.unlock();
                }
                
                // 读取进程输出
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        ParamAndLog.log(line);
                    }
                }
                
                // 等待进程完成
                int exitVal = currentProcess.waitFor();
                
                if (exitVal == 0) {
                    ParamAndLog.log("[-SYS-] 打包成功，路径: " + parameters.get("--dest") + File.separator + parameters.get("--name"));
                } else {
                    ParamAndLog.log("[-ERO-] 进程异常退出，返回值: " + exitVal, true);
                    // 清理残留文件
                    cleanupOutput(parameters.get("--dest"), parameters.get("--name"));
                }
                
            } catch (InterruptedException ie) {
                ParamAndLog.log("[-ATT-] 执行被取消");
                // 清理残留文件
                cleanupOutput(parameters.get("--dest"), parameters.get("--name"));
            } catch (Exception e) {
                ParamAndLog.log("[-ERO-] 执行异常: " + e.getMessage(), true);
                cleanupOutput(parameters.get("--dest"), parameters.get("--name"));
            } finally {
                // 确保资源被清理
                cleanupProcess();
                SwingUtilities.invokeLater(() -> Command.resetButtonState());
            }
        }, "jpackage-worker");
        
        workerThread.start();
        
        // 更新UI状态
        SwingUtilities.invokeLater(() -> {
            DefaultValue.buildBtn.setEnabled(false);
            DefaultValue.cancelBtn.setEnabled(true);
        });
        
        return 0;
    }
    
    /**
     * 取消当前正在执行的进程
     */
    public static void cancel() {
        processLock.lock();
        try {
            if (!isRunning.get() || currentProcess == null) {
                return;
            }
            
            ParamAndLog.log("[-ATT-] 尝试取消打包...");
            
            // 1. 中断工作线程
            if (workerThread != null && workerThread.isAlive()) {
                workerThread.interrupt();
            }
            
            // 2. 销毁进程树
            boolean killed = ProcessTree.killTree(currentProcess, 2);
            if (!killed) {
                ParamAndLog.log("[-WRN-] 未能完全销毁进程树", true);
            }
            
            // 3. 清理资源
            cleanupProcess();
            
            // 4. 恢复UI状态
            SwingUtilities.invokeLater(() -> {
                DefaultValue.buildBtn.setEnabled(true);
                DefaultValue.cancelBtn.setEnabled(false);
            });
            
            ParamAndLog.log("[-ATT-] 打包已中断");
            
        } finally {
            processLock.unlock();
        }
    }
    
    /**
     * 清理进程资源
     */
    private static void cleanupProcess() {
        processLock.lock();
        try {
            isRunning.set(false);
            
            if (currentProcess != null) {
                try {
                    if (currentProcess.isAlive()) {
                        currentProcess.destroyForcibly();
                    }
                } catch (Exception e) {
                    ParamAndLog.log("[-WRN-] 销毁进程时出错: " + e.getMessage(), true);
                } finally {
                    currentProcess = null;
                }
            }
            
            workerThread = null;
        } finally {
            processLock.unlock();
        }
    }
    
    /**
     * 清理输出目录
     */
    private static void cleanupOutput(String dest, String name) {
        if (dest == null || name == null) {
            return;
        }
        
        Path target = Paths.get(dest, name);
        if (!Files.exists(target)) {
            return;
        }
        
        try {
            Files.walk(target)
                .sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(file -> {
                    if (!file.delete()) {
                        ParamAndLog.log("[-WRN-] 无法删除文件: " + file.getAbsolutePath());
                    }
                });
            ParamAndLog.log("[-SYS-] 已清理残留目录: " + target);
        } catch (IOException e) {
            ParamAndLog.log("[-SYS-] 清理目录失败 (可能被锁定): " + target);
        }
    }
    
    /**
     * 检查是否有正在运行的进程
     */
    public static boolean isRunning() {
        return isRunning.get();
    }
    
    /**
     * 进程树管理工具类
     */
    static class ProcessTree {
        private static final boolean IS_WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");
        
        /**
         * 销毁整个进程树
         */
        public static boolean killTree(Process process, long timeoutSeconds) {
            if (process == null || !process.isAlive()) {
                return true;
            }
            
            try {
                long pid = process.pid();
                
                // 首先尝试优雅终止
                boolean graceful = destroyAndWaitFor(process, timeoutSeconds);
                
                if (!graceful) {
                    // 强制终止进程树
                    if (IS_WINDOWS) {
                        // Windows: /T = 同时杀子树，/F = 强制
                        runCommand("taskkill", "/T", "/F", "/PID", String.valueOf(pid));
                    } else {
                        // Unix: 杀进程组（jpackage子进程会继承pgid）
                        try {
                            runCommand("kill", "-9", "--", "-" + pid);
                        } catch (Exception e) {
                            // 如果进程组不存在，直接杀进程
                            runCommand("kill", "-9", String.valueOf(pid));
                        }
                    }
                }
                
                return true;
            } catch (Exception e) {
                ParamAndLog.log("[-WRN-] 销毁进程树失败: " + e.getMessage(), true);
                return false;
            }
        }
        
        /**
         * 优雅地销毁进程并等待
         */
        private static boolean destroyAndWaitFor(Process process, long timeoutSeconds) throws InterruptedException {
            if (process == null || !process.isAlive()) {
                return true;
            }
            
            process.destroy();
            return process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        }
        
        /**
         * 执行系统命令
         */
        private static void runCommand(String... command) throws Exception {
            Process process = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .start();
            
            boolean completed = process.waitFor(3, TimeUnit.SECONDS);
            if (!completed) {
                process.destroyForcibly();
                throw new RuntimeException("命令执行超时: " + String.join(" ", command));
            }
            
            if (process.exitValue() != 0) {
                throw new RuntimeException("命令执行失败: " + String.join(" ", command));
            }
        }
    }
}