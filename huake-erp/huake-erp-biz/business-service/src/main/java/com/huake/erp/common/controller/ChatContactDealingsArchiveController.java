package com.huake.erp.common.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.chat.vo.resp.ChatContactAssociatedOtherArchiveRespVo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import com.huake.erp.common.service.ChatContactDealingsArchiveService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "contact/dealings/archive")
@Api(tags = "服务商（服务商）与沟通联系人关联档案管理")
public class ChatContactDealingsArchiveController {

    @Resource
    private ChatContactDealingsArchiveService chatContactDealingsArchiveService;


    @ApiOperation("根据whatsApp联系人id获取服务商 关联档案信息")
    @GetMapping({"/associated/infos/{whatsAppContactId}"})
    public BaseResult<ChatContactAssociatedOtherArchiveRespVo> getAssociatedDealingsInfo(@PathVariable("whatsAppContactId") Long whatsAppContactId) {
        return chatContactDealingsArchiveService.getAssociatedDealingsInfo(whatsAppContactId);
    }

    @ApiOperation("模糊搜索主关联服务商对应联系人列表")
    @PostMapping({"/primary/contacts"})
    public BaseResult<Page<PrimaryAssociatedArchiveContactInfo>> getPrimaryDealingsContacts(@RequestBody AssociatedContactReqVo reqVo) {
        return chatContactDealingsArchiveService.getPrimaryDealingsContacts(reqVo);
    }
}
