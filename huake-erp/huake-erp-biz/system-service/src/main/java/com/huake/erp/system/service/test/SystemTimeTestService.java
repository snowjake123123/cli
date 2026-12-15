package com.huake.erp.system.service.test;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.incrementer.DefaultIdentifierGenerator;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.vo.req.SystemTimeSetReqVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 设置测试主机的真实系统时间，空时间时检查并恢复网络校时。
 *
 * @author 杨海生
 * @since 2026-11-02
 */
@Slf4j
@Service
public class SystemTimeTestService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);

    /**
     * 设置指定北京时间；未传时间时，仅在未启用或未完成同步时恢复网络校时。
     *
     * @param request 可为空的时间请求
     * @return 操作后的北京时间
     * @throws ServiceException 参数错误、系统不支持或校时失败时抛出
     */
    public synchronized String update(SystemTimeSetReqVo request) {
        // 1. 校验主机环境，空白时间走自动校时，非空时间严格解析后才执行命令。
        checkOperatingSystem();
        String systemTime = request == null ? null : request.getSystemTime();
        Instant target = null;
        if (systemTime != null && !systemTime.isBlank()) {
            try {
                LocalDateTime parsed = LocalDateTime.parse(systemTime, FORMAT);
                if (parsed.getYear() < 2000 || parsed.getYear() > 2099) {
                    throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
                }
                target = parsed.atZone(ZONE).toInstant();
            } catch (DateTimeParseException ex) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }

        // 2. 命令失败也可能已改变主机时间，退出改时流程时统一清理雪花时间戳。
        try {
            if (target == null) {
                log.info("检查测试主机网络校时开始");
                synchronizeClock();
            } else {
                log.info("设置测试主机时间开始，target={}", target);
                setNtpEnabled(false);
                setClock(target);
            }
        } finally {
            resetSnowflakeTimestamps();
        }

        // 3. 仅在改时或同步校验通过后返回当前时间。
        String result = FORMAT.format(LocalDateTime.now(ZONE));
        log.info("测试主机时间操作完成，serverTime={}", result);
        return result;
    }

    /**
     * 清理本 JVM 中 MyBatis-Plus 和 Hutool 雪花实例的上次生成时间，允许临时测试回拨。
     */
    private void resetSnowflakeTimestamps() {
        try {
            Set<Object> generators = new HashSet<>();
            generators.add(DefaultIdentifierGenerator.getInstance());
            generators.add(ReflectUtil.getFieldValue(IdWorker.class, "IDENTIFIER_GENERATOR"));
            for (SqlSessionFactory factory : SpringUtil.getBeansOfType(SqlSessionFactory.class).values()) {
                generators.add(GlobalConfigUtils.getGlobalConfig(factory.getConfiguration()).getIdentifierGenerator());
            }

            Set<Object> sequences = new HashSet<>();
            sequences.add(IdUtil.getSnowflake());
            for (Object generator : generators) {
                if (generator instanceof DefaultIdentifierGenerator) {
                    sequences.add(ReflectUtil.getFieldValue(generator, "sequence"));
                }
            }
            // shortcut: 仅供临时测试且不保证 ID 唯一性，正式使用需改为抗回拨方案。
            for (Object sequence : sequences) {
                synchronized (sequence) {
                    ReflectUtil.setFieldValue(sequence, "lastTimestamp", -1L);
                }
            }
            log.warn("测试改时后已清理本 JVM 雪花 ID 时间戳，instanceCount={}", sequences.size());
        } catch (RuntimeException ex) {
            log.error("清理测试改时后的雪花 ID 时间戳失败", ex);
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
        }
    }

    /**
     * 拒绝不能直接操作宿主机时钟的运行环境。
     */
    private void checkOperatingSystem() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.startsWith("windows") && !os.startsWith("linux")) {
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_OS_UNSUPPORTED);
        }
        if (os.startsWith("linux") && (Files.exists(Path.of("/.dockerenv"))
                || Files.exists(Path.of("/run/.containerenv")) || !Files.isDirectory(Path.of("/run/systemd/system")))) {
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_OS_UNSUPPORTED);
        }
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    /**
     * 检查 Windows 校时服务运行状态或 Linux NTP 启用状态。
     */
    private boolean readNtpEnabled() {
        String result = isWindows()
                ? powershell("(Get-Service -Name W32Time).Status -eq 'Running'")
                : runCommand(List.of("timedatectl", "show", "--property=NTP", "--value"));
        if (!List.of("true", "false", "yes", "no").contains(result.toLowerCase(Locale.ROOT))) {
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
        }
        return result.equalsIgnoreCase("true") || result.equalsIgnoreCase("yes");
    }

    /**
     * 设置模拟时间时停用自动校时，恢复网络校时时重新启用。
     * Windows 恢复时永久允许任意幅度的网络时间校正，并禁用可能缓存模拟日期的 SSL 估时。
     */
    private void setNtpEnabled(boolean enabled) {
        if (isWindows()) {
            if (enabled) {
                // 手工模拟可能偏离真实时间多天，解除 Windows 默认的 15 小时校正限制。
                powershell("""
                        $path = 'HKLM:\\SYSTEM\\CurrentControlSet\\Services\\W32Time\\Config'
                        foreach ($name in 'MaxPosPhaseCorrection', 'MaxNegPhaseCorrection') {
                            New-ItemProperty -LiteralPath $path -Name $name -PropertyType DWord -Value -1 -Force | Out-Null
                        }
                        # SSL 估时缓存可能停留在模拟日期；完全禁用需按 Windows 要求重启主机。
                        New-ItemProperty -LiteralPath $path -Name 'UtilizeSslTimeData' -PropertyType DWord -Value 0 -Force | Out-Null
                        Start-Service -Name W32Time
                        """);
            } else {
                powershell("Stop-Service -Name W32Time");
            }
        } else {
            runCommand(List.of("timedatectl", "--no-ask-password", "set-ntp", Boolean.toString(enabled)));
        }
    }

    /**
     * 使用主机已有时间源恢复同步，不依赖 JVM 内存基线。
     */
    private void synchronizeClock() {
        if (readNtpEnabled() && isClockSynchronized()) {
            log.info("测试主机已完成网络校时，无需同步");
            return;
        }
        FileTime previousSync = isWindows() ? null : readTimesyncMarker();
        boolean requireFreshSample = false;
        // 重启校时服务，避免沿用手工改时前的旧同步状态。
        setNtpEnabled(false);
        try {
            if (isWindows()) {
                // 停止服务期间先对齐，避免服务在未来日期建立同步基线。
                alignWindowsClock();
            }
        } finally {
            // 采样失败也恢复自动校时服务，保留恢复请求的目标状态。
            setNtpEnabled(true);
        }
        if (isWindows()) {
            String result = runCommand(List.of("w32tm", "/resync", "/rediscover"));
            log.info("Windows 网络校时命令结果，result={}", result);
        } else {
            String chrony = runCommand(List.of("systemctl", "list-units", "chronyd.service", "chrony.service",
                    "--type=service", "--state=running", "--no-legend", "--no-pager"));
            if (!chrony.isBlank()) {
                // chrony 默认渐进校时，允许下一次新采样直接跳时以恢复模拟的大幅偏差。
                runCommand(List.of("chronyc", "makestep", "0.1", "1"));
                runCommand(List.of("chronyc", "burst", "1/2"));
                runCommand(List.of("chronyc", "waitsync", "10", "0.1", "0", "1"));
            } else {
                requireFreshSample = true;
            }
        }
        long started = System.nanoTime();
        while (System.nanoTime() - started < TimeUnit.SECONDS.toNanos(20)) {
            if (isClockSynchronized() && (!requireFreshSample || !Objects.equals(previousSync, readTimesyncMarker()))) {
                return;
            }
            try {
                TimeUnit.MILLISECONDS.sleep(500);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
            }
        }
        log.error("测试主机网络校时未在限定时间内完成");
        throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
    }

    /**
     * 先按已配置的 NTP 源对齐大幅偏差，避免 Windows 拒绝恢复手工设置的未来时间。
     */
    private void alignWindowsClock() {
        log.info("按现有 Windows NTP 时间源检查并对齐主机时间偏差");
        powershell("""
                $path = 'HKLM:\\SYSTEM\\CurrentControlSet\\Services\\W32Time\\Parameters'
                $local = Get-ItemProperty -LiteralPath $path
                $policy = Get-ItemProperty -LiteralPath 'HKLM:\\SOFTWARE\\Policies\\Microsoft\\W32Time\\Parameters' `
                    -ErrorAction SilentlyContinue
                $type = if ($policy.Type) { $policy.Type } else { $local.Type }
                if ($type -ne 'NTP') { return }
                $peers = if ($policy.NtpServer) { $policy.NtpServer } else { $local.NtpServer }
                $peer = (($peers.Trim() -split '\\s+')[0] -split ',')[0]
                if ([string]::IsNullOrWhiteSpace($peer)) { throw 'No configured NTP peer' }
                $samples = @(w32tm /stripchart "/computer:$peer" /samples:1 /rdtsc)
                if ($LASTEXITCODE -ne 0) { throw 'NTP sample command failed' }
                $data = @($samples | Where-Object { $_ -match '^\\d+,\\s*\\d+,\\s*\\d+,' })
                if ($data.Count -ne 1) { throw 'No unique NTP sample' }
                $fields = $data[0] -split ','
                if ($fields.Count -ne 5) { throw 'Invalid NTP sample fields' }
                $culture = [Globalization.CultureInfo]::InvariantCulture
                $delay = [double]::Parse($fields[3], $culture)
                $offset = [double]::Parse($fields[4], $culture)
                if ([double]::IsNaN($delay) -or [double]::IsInfinity($delay) -or $delay -lt 0 -or $delay -gt 5 `
                    -or [double]::IsNaN($offset) -or [double]::IsInfinity($offset)) { throw 'Invalid NTP sample' }
                if ([Math]::Abs($offset) -gt 1) {
                    $target = [DateTime]::UtcNow.AddSeconds($offset)
                    if ($target.Year -lt 2000 -or $target.Year -gt 2099) { throw 'NTP time out of supported range' }
                    Set-Date -Date $target.ToLocalTime() | Out-Null
                }
                """);
    }

    /**
     * timesyncd 成功采样会更新时间戳，避免内核残留的已同步标记造成误报。
     */
    private FileTime readTimesyncMarker() {
        Path marker = Path.of("/run/systemd/timesync/synchronized");
        try {
            return Files.exists(marker) ? Files.getLastModifiedTime(marker) : null;
        } catch (IOException ex) {
            log.error("读取网络校时采样标记失败", ex);
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
        }
    }

    /**
     * 检查实际同步状态，不能将服务已开启当作同步成功。
     */
    private boolean isClockSynchronized() {
        if (isWindows()) {
            // 只取固定顺序行中的数值，兼容中英文系统；排除未同步及本地时钟层级。
            String result = powershell("$status = @(w32tm /query /status); "
                    + "if ($LASTEXITCODE -ne 0 -or $status.Count -lt 2) { 'False' } else { "
                    + "$leap = [regex]::Match($status[0], ':\\s*([0-3])').Groups[1].Value; "
                    + "$stratum = [regex]::Match($status[1], ':\\s*([0-9]+)').Groups[1].Value; "
                    + "($leap -match '^[012]$') -and ([int]$stratum -ge 2) -and ([int]$stratum -le 15) }");
            return "true".equalsIgnoreCase(result);
        }
        return "yes".equalsIgnoreCase(runCommand(List.of("timedatectl", "show",
                "--property=NTPSynchronized", "--value")));
    }

    /**
     * 使用参数数组及已解析时间，禁止将请求原文交给 shell 执行。
     */
    private void setClock(Instant target) {
        long started = System.nanoTime();
        if (isWindows()) {
            powershell("Set-Date -Date ([DateTimeOffset]::FromUnixTimeMilliseconds("
                    + target.toEpochMilli() + ").LocalDateTime) | Out-Null");
        } else {
            runCommand(List.of("date", "--utc", "--set=@" + target.getEpochSecond()));
        }
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        long difference = Instant.now().toEpochMilli() - target.toEpochMilli();
        if (difference < -2000 || difference > elapsedMillis + 2000) {
            log.error("主机改时后校验失败，target={}, differenceMillis={}", target, difference);
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
        }
    }

    private String powershell(String command) {
        return runCommand(List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                "$ErrorActionPreference='Stop'; " + command));
    }

    /**
     * 子进程限时执行，输出先写临时文件防止管道阻塞；失败不报告成功。
     */
    private String runCommand(List<String> command) {
        Process process = null;
        Path output = null;
        try {
            output = Files.createTempFile("erp-system-time-", ".log");
            process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(output.toFile()).start();
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                throw new IOException("System time command timed out");
            }
            String result;
            try (InputStream stream = Files.newInputStream(output)) {
                result = new String(stream.readNBytes(4096), StandardCharsets.UTF_8).trim();
            }
            if (process.exitValue() != 0) {
                throw new IOException("System time command exited " + process.exitValue() + ": " + result);
            }
            return result;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.error("主机时间命令被中断", ex);
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
        } catch (IOException ex) {
            log.error("主机时间命令执行失败，command={}", command.get(0), ex);
            throw new ServiceException(CommonErrorCode.SYSTEM_TIME_COMMAND_FAILED);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            if (output != null) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ex) {
                    log.warn("主机时间命令临时输出文件清理失败，path={}", output, ex);
                }
            }
        }
    }
}
