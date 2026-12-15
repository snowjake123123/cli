package com.huake.erp.common.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.service.ArchiveChatRelationActivePromptService;
import com.huake.erp.common.service.ArchiveChatRelationActiveService;
import com.huake.erp.common.service.ArchiveChatRelationContactService;
import com.huake.erp.common.vo.ArchiveActiveAssociationVo;
import com.huake.erp.common.vo.ArchiveActiveContactVo;
import com.huake.erp.common.vo.ArchiveActiveVo;
import com.huake.erp.common.vo.resp.ArchiveActiveContactRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
* 沟通与档案关联关系表 服务类
*
* @author heyangyang
* @since 2025-11-24
*/
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "archive/relation")
@Slf4j
@Api(tags = "手动设置沟通和档案建立关联关系管理")
public class ArchiveChatRelationActiveController {

    @Resource
    private ArchiveChatRelationActiveService archiveChatRelationActiveService;
    @Resource
    private ArchiveChatRelationActivePromptService archiveChatRelationActivePromptService;
    @Resource
    private ArchiveChatRelationContactService archiveChatRelationContactService;

    @PostMapping("create/association")
    @SysLog(value = "chat联系人手动触发档案关联", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "chat联系人手动触发档案关联")
    public BaseResult<String> createAssociation(@RequestBody ArchiveActiveAssociationVo archiveActiveAssociationVo) {
        return archiveChatRelationActiveService.createAssociation(archiveActiveAssociationVo);
    }

    @PostMapping("del/association")
    @SysLog(value = "chat联系人手动删除档案关联", logType = LogEnumType.DEL)
    @ApiOperation(value = "chat联系人手动删除档案关联")
    public BaseResult<Void> deleteAssociation(@RequestBody ArchiveActiveVo archiveActiveVo) {
        return archiveChatRelationActiveService.deleteAssociation(archiveActiveVo);
    }

    @PostMapping("create/verify/prompt")
    @ApiOperation(value = "chat联系人手动修改档案提示语")
    public BaseResult<String> verifyPrompt(@RequestBody ArchiveActiveAssociationVo archiveActiveAssociationVo) {
        return archiveChatRelationActivePromptService.verifyPrompt(archiveActiveAssociationVo);
    }

    @PostMapping("del/verify/prompt")
    @ApiOperation(value = "chat联系人手动删除档案提示语")
    public BaseResult<String> deleteVerifyPrompt(@RequestBody ArchiveActiveVo archiveActiveVo) {
        return archiveChatRelationActivePromptService.deleteVerifyPrompt(archiveActiveVo);
    }

    @PostMapping("contact/page")
    @ApiOperation(value = "查询联系人列表")
    public BaseResult<Page<ArchiveActiveContactRespVo>> contactPage(@RequestBody ArchiveActiveContactVo archiveActiveContactVo) {
        return archiveChatRelationContactService.contactPage(archiveActiveContactVo);
    }
}
