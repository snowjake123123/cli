package com.huake.erp.fms.controller;

import com.huake.erp.fms.service.FmsInputInvoiceMigrationService;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceMigrationRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 进项发票历史数据迁移控制层
 * <p>将备份表 fms_input_invoice_bak_20260928 及旧关联表中的历史进项发票
 * 迁移到重构后的新表结构，接口可重复执行（按旧 invoice_id 幂等跳过）。</p>
 * <p>迁移改为异步执行：首次全量迁移含数千行落库，同步执行会超过网关超时时间
 * （现象：后台实际已执行完成，但调用方收到超时）。调用后立即返回，
 * 执行状态与结果通过 /migration/status 查询；AtomicBoolean 防止并发重复执行。</p>
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Slf4j
@RestController
@Api(tags = "进项发票历史数据迁移")
@RequestMapping(ApiUrlConstant.FMS + "input/invoice")
public class FmsInputInvoiceMigrationController {

    /** 迁移执行中标记（防止并发重复执行） */
    private final AtomicBoolean migrateRunning = new AtomicBoolean(false);

    /** 最近一次迁移结果（异步执行完成后可查询） */
    private volatile BaseResult<FmsInputInvoiceMigrationRespVo> lastMigrateResult;

    /** 最近一次迁移异常信息 */
    private volatile String lastMigrateError;

    /** 单线程执行器：迁移任务串行化 */
    private final ExecutorService migrateExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "input-invoice-migration");
        thread.setDaemon(true);
        return thread;
    });

    @Resource
    private FmsInputInvoiceMigrationService fmsInputInvoiceMigrationService;

    /**
     * 进项发票历史数据迁移（异步执行，立即返回）
     * <p>执行状态与结果通过 /migration/status 查询。</p>
     */
    @ApiOperation("进项发票历史数据迁移（异步执行，migration/status 查询结果）")
    @PostMapping("migration")
    @SysLog(logType = LogEnumType.INSERT, value = "进项发票旧数据迁移到新表结构中")
    public BaseResult<String> migration() {
        if (!migrateRunning.compareAndSet(false, true)) {
            return BaseResult.ofFail("进项发票迁移正在执行中，请稍后通过 migration/status 查询结果");
        }
        lastMigrateError = null;
        lastMigrateResult = null;
        migrateExecutor.execute(() -> {
            try {
                lastMigrateResult = fmsInputInvoiceMigrationService.migrate();
                log.info("进项发票历史数据迁移异步执行完成");
            } catch (Exception e) {
                log.error("进项发票历史数据迁移异步执行失败", e);
                lastMigrateError = e.getMessage();
            } finally {
                migrateRunning.set(false);
            }
        });
        return BaseResult.ofSuccess("进项发票迁移已开始后台执行，请通过 POST /fms/input/invoice/migration/status 查询进度与结果");
    }

    /**
     * 进项发票迁移执行状态与结果查询
     */
    @ApiOperation("进项发票迁移执行状态与结果查询")
    @PostMapping("migration/status")
    public BaseResult<Map<String, Object>> migrationStatus() {
        Map<String, Object> status = new HashMap<>();
        boolean running = migrateRunning.get();
        status.put("running", running);
        status.put("finished", !running && (lastMigrateResult != null || lastMigrateError != null));
        if (lastMigrateError != null) {
            status.put("error", lastMigrateError);
        }
        if (lastMigrateResult != null) {
            status.put("result", lastMigrateResult.getData());
        }
        return BaseResult.ofSuccess(status);
    }

    @ApiOperation("清除历史数据迁移导入的数据")
    @PostMapping("migration/clean")
    @SysLog(logType = LogEnumType.DEL, value = "清除历史数据迁移导入的数据")
    public BaseResult<String> cleanMigration() {
        return fmsInputInvoiceMigrationService.cleanMigratedData();
    }

    @ApiOperation("修复发票存根核销明细的历史发票id映射")
    @PostMapping("migration/repairWriteOff")
    @SysLog(logType = LogEnumType.UPDATE, value = "修复发票存根核销明细的历史发票id映射")
    public BaseResult<String> repairWriteOffSourceInvoiceId() {
        return fmsInputInvoiceMigrationService.repairWriteOffSourceInvoiceId();
    }
}
