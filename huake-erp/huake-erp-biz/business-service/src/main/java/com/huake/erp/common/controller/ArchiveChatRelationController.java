package com.huake.erp.common.controller;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.api.dto.ArchiveChatRelationBatchDto;
import com.huake.erp.common.service.ArchiveChatRelationService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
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
@Api(tags = "沟通和档案建立关联关系管理")
public class ArchiveChatRelationController {

    @Resource
    private ArchiveChatRelationService archiveChatRelationService;

    @IgnoreAuth
    @PostMapping("batch/associate/archive/relation")
    @ApiOperation(value = "chat联系人触发档案联系人关联关系信息")
    public BaseResult<Void> batchAssociateArchiveRelation(@RequestBody ArchiveChatRelationBatchDto relationBatchDto) {
        log.info("聊天平台联系人和档案建立关联关系信息, 参数：{}", JSON.toJSONString(relationBatchDto));
        return archiveChatRelationService.batchAssociateArchiveRelation(relationBatchDto);
    }


}
