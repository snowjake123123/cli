package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import com.huake.erp.crm.vo.resp.CrmChatPageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分管人信息
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Mapper
public interface CrmChatMapper extends BaseMapper<CrmCustomerBase> {
    /**
     * 获取客户列表
     *
     * @param page  分页参数
     * @param reqVo 请求参数
     * @return 客户列表
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmChatPageRespVo> page(@Param("page") Page<CrmChatPageRespVo> page, @Param("record") CrmChatPageReqVo reqVo);

    /**
     * 获取私海客户和公海客户部门信息
     *
     * @param reqVo 请求参数
     * @return 部门信息
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectPrivateAndOpenUserId(@Param("record") CrmChatPageReqVo reqVo);

    /**
     * 获取公海客户部门信息
     *
     * @param reqVo 获取部门参数
     * @return 部门信息
     */
    List<String> selectOpenDeptId(@Param("record") CrmChatPageReqVo reqVo);

//    /**
//     * 获取静默客户以及黑名单的数据
//     *
//     * @param reqVo 获取部门参数
//     * @return 部门信息
//     */
//    Integer countOtherCustomerCount(CrmChatPageReqVo reqVo);
}
