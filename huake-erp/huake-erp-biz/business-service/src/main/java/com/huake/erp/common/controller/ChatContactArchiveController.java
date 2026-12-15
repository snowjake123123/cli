package com.huake.erp.common.controller;

import com.huake.erp.business.api.dto.ArchiveRelationArchiveInfoDto;
import com.huake.erp.business.api.dto.ArchiveRelationStatusDto;
import com.huake.erp.business.api.dto.ChatContactQueryReqDto;
import com.huake.erp.common.service.ChatContactArchiveService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "contact/archive")
@Api(tags = "沟通联系人关联档案管理")
public class ChatContactArchiveController {

    @Resource
    private ChatContactArchiveService chatContactArchiveService;

    @ApiOperation("根据沟通联系人信息获取 关联档案状态")
    @PostMapping({"/status"})
    public List<ArchiveRelationStatusDto> getChatContactArchiveStatus(@RequestBody ChatContactQueryReqDto reqVo) {
        return chatContactArchiveService.getChatContactArchiveStatus(reqVo);
    }


    @ApiOperation("根据沟通联系人信息获取 建档公司信息")
    @GetMapping({"/info"})
    public ArchiveRelationArchiveInfoDto getChatContactArchiveStatusAndCompany(@RequestParam("whatsAppContactId") Long whatsAppContactId) {
        return chatContactArchiveService.getChatContactArchiveStatusAndCompany(whatsAppContactId);
    }

}
