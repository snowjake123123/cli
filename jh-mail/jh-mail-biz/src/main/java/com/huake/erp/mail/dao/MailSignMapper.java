package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.entity.MailSign;
import com.huake.erp.mail.vo.sign.MailSignReqVo;
import com.huake.erp.mail.vo.sign.MailSignVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮箱签名信息表(MailSign)表数据库访问层
 *
 * @author sunxk
 * @since 2023-02-16
 */
@Mapper
public interface MailSignMapper extends BaseMapper<MailSign> {

    /**
     * 通过ID查询单条数据
     *
     * @param signId 主键
     * @return 实例对象
     */
    MailSignVo queryById(@Param("signId") Long signId);

    /**
     * 查询分页数据
     *
     * @param reqVo 查询条件
     * @param page  分页对象
     * @return 对象列表
     */
    Page<MailSignVo> getPage(Page<MailSignVo> page, @Param("condition") MailSignReqVo reqVo);


    /**
     * 查询分页数据
     *
     * @param reqVo 查询条件
     * @return 对象列表
     */
    List<MailSignVo> getOrgMailSignList(@Param("condition") MailSignReqVo reqVo);


    /**
     * 设置默认邮箱签名
     *
     * @param signId   签名id
     * @param orgId    组织id
     * @param signType 签名类型
     * @return int
     */
    int updateDefaultSign(@Param("signId") Long signId,
                          @Param("orgId") Long orgId,
                          @Param("signType") Integer signType,
                          @Param("accountId") Long accountId);


    /**
     * 查询邮件签名内容
     *
     * @param reqVo 查询条件
     * @return 对象列表
     */
    List<MailSignVo> getSelfMailSign(@Param("condition") MailSignReqVo reqVo);

}

