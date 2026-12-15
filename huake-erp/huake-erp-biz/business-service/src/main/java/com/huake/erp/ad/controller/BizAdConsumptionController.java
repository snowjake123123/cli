package com.huake.erp.ad.controller;

import com.huake.erp.ad.service.BizAdConsumptionService;
import com.huake.erp.ad.vo.req.AdConsumptionReqVo;
import com.huake.erp.ad.vo.resp.AdChannelCardVo;
import com.huake.erp.ad.vo.resp.AdConsumptionImportRespVo;
import com.huake.erp.ad.vo.resp.AdConsumptionPageVo;
import com.huake.erp.ad.vo.resp.AdConsumptionSummaryVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;

import java.net.URLEncoder;
import java.util.List;

import cn.hutool.core.io.IoUtil;

/**
 * 广告消费台账Controller
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@RestController
@Api(tags = "消费台账接口")
@RequestMapping(ApiUrlConstant.AD + "consumption")
public class BizAdConsumptionController {

    @Resource
    private BizAdConsumptionService consumptionService;

    @ApiOperation("月度消费数据列表")
    @PostMapping("/list")
    public BaseResult<List<AdConsumptionPageVo>> list(@RequestBody AdConsumptionReqVo reqVo) {
        return consumptionService.listConsumption(reqVo);
    }

    @ApiOperation("渠道概览卡片数据（消费台账，不按数据权限过滤）")
    @GetMapping("/channel-cards")
    public BaseResult<List<AdChannelCardVo>> listChannelCards() {
        return consumptionService.listChannelCards();
    }

    @ApiOperation("年度KPI汇总指标")
    @GetMapping("/summary")
    public BaseResult<AdConsumptionSummaryVo> summary(
            @RequestParam(value = "channelName", required = false) String channelName,
            @RequestParam(value = "shopAccountId", required = false) String shopAccountId,
            @RequestParam(value = "year", required = false) Integer year) {
        return consumptionService.getConsumptionSummary(channelName, shopAccountId, year);
    }

    @ApiOperation("查询某渠道某年某月的均摊消耗合计（新增月度台账弹窗）")
    @GetMapping("/amortized")
    public BaseResult<Double> amortized(
            @RequestParam(value = "channelName", required = false) String channelName,
            @RequestParam(value = "shopAccountId", required = false) String shopAccountId,
            @RequestParam(value = "statYear", required = false) Integer statYear,
            @RequestParam(value = "statMonth", required = false) Integer statMonth) {
        return consumptionService.getAmortizedForMonth(channelName, shopAccountId, statYear, statMonth);
    }

    @ApiOperation("保存/更新消费记账数据")
    @PostMapping("/save")
    @SysLog(value = "保存消费记账数据", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@RequestBody AdConsumptionReqVo reqVo) {
        return consumptionService.saveConsumption(reqVo);
    }

    @ApiOperation("批量删除消费记账数据")
    @PostMapping("/delete")
    @SysLog(value = "删除消费记账数据", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return consumptionService.deleteConsumption(ids);
    }

    @ApiOperation("消费台账Excel批量导入")
    @PostMapping("/import")
    public BaseResult<AdConsumptionImportRespVo> importExcel(
            @RequestParam("file") MultipartFile file,
            HttpServletResponse response) {
        return consumptionService.importConsumption(file, response);
    }

    @ApiOperation("下载消费台账Excel导入模板")
    @GetMapping("/download-template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        // 直接返回预置模板文件（templates/adImportTemplate.xlsx），不再通过 POI 动态生成
        ClassPathResource resource = new ClassPathResource("templates/adImportTemplate.xlsx");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("广告消费台账导入模板", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
        try (InputStream in = resource.getInputStream()) {
            IoUtil.copy(in, response.getOutputStream());
        }
    }
}
