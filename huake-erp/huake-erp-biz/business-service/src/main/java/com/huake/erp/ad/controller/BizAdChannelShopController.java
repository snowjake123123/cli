package com.huake.erp.ad.controller;

import com.huake.erp.ad.service.BizAdChannelShopService;
import com.huake.erp.ad.vo.req.AdChannelShopSaveReqVo;
import com.huake.erp.ad.vo.resp.AdChannelShopPageVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 广告渠道店铺配置 Controller（PRD 4.1.3）
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@RestController
@Api(tags = "广告渠道店铺配置接口")
@RequestMapping(ApiUrlConstant.AD + "channel-shop")
public class BizAdChannelShopController {

    @Resource
    private BizAdChannelShopService channelShopService;

    @ApiOperation("渠道店铺配置列表（按渠道/来源方式筛选）")
    @GetMapping("/list")
    public BaseResult<List<AdChannelShopPageVo>> list(
            @RequestParam(value = "channelId", required = false) Long channelId,
            @RequestParam(value = "channelNameList", required = false) List<String> channelNameList,
            @RequestParam(value = "sourceWayList", required = false) List<String> sourceWayList) {
        return channelShopService.listChannelShop(channelId, channelNameList, sourceWayList);
    }

    @ApiOperation("渠道店铺漏斗（渠道名称/来源方式去重值）")
    @GetMapping("/funnel")
    public BaseResult<List<AdFunnelOptionVo>> funnelOptions(
            @RequestParam("fieldType") String fieldType,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return channelShopService.listShopFunnel(fieldType, keyword);
    }

    @ApiOperation("按渠道查询启用的店铺选项（申请单店铺下拉级联）")
    @GetMapping("/options")
    public BaseResult<List<AdChannelShopPageVo>> options(@RequestParam(value = "channelName", required = false) String channelName) {
        return channelShopService.listShopOption(channelName);
    }

    @ApiOperation("新增/更新渠道店铺配置")
    @PostMapping("/save")
    @SysLog(value = "新增/更新渠道店铺配置", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@RequestBody AdChannelShopSaveReqVo reqVo) {
        return channelShopService.saveChannelShop(reqVo);
    }

    @ApiOperation("删除渠道店铺配置")
    @PostMapping("/delete/{shopId}")
    @SysLog(value = "删除渠道店铺配置", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable("shopId") String shopId) {
        return channelShopService.deleteChannelShop(shopId);
    }

    @ApiOperation("启用/停用渠道店铺配置")
    @PostMapping("/toggle-status")
    @SysLog(value = "启用/停用渠道店铺配置", logType = LogEnumType.UPDATE)
    public BaseResult<Object> toggleStatus(@RequestBody Map<String, Object> body) {
        String shopId = parseStringValue(body.get("shopId"));
        Integer status = parseIntValue(body.get("status"));
        return channelShopService.toggleStatus(shopId, status);
    }

    /**
     * 兼容前端数值/字符串类型转 String
     */
    private String parseStringValue(Object value) {
        if (value == null) {
            return null;
        }
        return value.toString().trim();
    }

    /**
     * 兼容前端数值/字符串类型转 Integer
     */
    private Integer parseIntValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.valueOf(value.toString().trim());
    }
}
