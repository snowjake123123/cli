package com.huake.erp.business.controller;

import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.service.BizChatGroupService;
import com.huake.erp.business.service.BizChatMemberService;
import com.huake.erp.business.vo.resp.BizChatMemberVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售询价单聊天组群表(BizChatGroup)表控制层
 *
 * @author sunxk
 * @since 2023-03-25
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "chat/group")
@Api(tags = "询价纪要群组")
public class BizChatGroupController {

    @Resource
    private BizChatGroupService chatGroupService;

    @Resource
    private BizChatMemberService chatMemberService;


    /**
     * 查询聊天组详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "查询聊天组详情")
    public BaseResult<BizChatGroup> queryById(@PathVariable("id") Long id) {
        return this.chatGroupService.queryById(id);
    }


    /**
     * 查询群组内未删除的不包含自己的群员
     *
     * @param groupId 主键
     * @return 单条数据
     */
    @GetMapping("getExcludingSelfMembers/{groupId}")
    @ApiOperation(value = "查询不包含自己的群组成员")
    public BaseResult<List<BizChatMemberVo>> getExcludingSelfMembers(@PathVariable("groupId") Long groupId) {
        return this.chatMemberService.getExcludingSelfMembers(groupId);
    }

    /**
     * 查询群组内未删除的包含自己的群员
     *
     * @param groupId 主键
     * @return 单条数据
     */
    @GetMapping("getIncludedSelfMembers/{groupId}")
    @ApiOperation(value = "查询包含自己的群组成员")
    public BaseResult<List<BizChatMemberVo>> getIncludedSelfMembers(@PathVariable("groupId") Long groupId) {
        return this.chatMemberService.getIncludedSelfMembers(groupId);
    }


}

