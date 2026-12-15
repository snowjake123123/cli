package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.entity.MailBrand;
import com.huake.erp.mail.vo.MailBrandVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.PageVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 邮箱品牌信息表(MailBrand)表数据库访问层
 *
 * @author sunxk
 * @since 2023-02-03
 */
@Mapper
public interface MailBrandMapper extends BaseMapper<MailBrand> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    MailBrandVo queryById(Long id);

    /**
     * 查询分页数据
     *
     * @param page      分页对象
     * @param condition 查询条件
     * @return 对象列表
     */
    Page<MailBrandVo> getPage(Page<MailBrandVo> page, @Param("condition") PageVO condition);

    /**
     * 查询分页数据
     *
     * @param condition 查询条件
     * @return 对象列表
     */
    List<MailBrandVo> getList(@Param("condition") KeywordVo condition);

    /**
     * 设置默认邮箱品牌
     *
     * @param brandId 邮箱品牌id
     * @param orgId   组织id
     * @return int
     */
    int updateDefaultMailBrand(@Param("brandId") Long brandId, @Param("orgId") Long orgId);

    /**
     * 批量保存邮箱品牌
     *
     * @param mails 邮箱品牌集合
     * @return 保存条数
     */
    int saveBatchMailBrandOrg(@Param("mails") Collection<MailBrand> mails);

    /**
     * 根据重试次数查询邮箱品牌列表
     *
     * @param retryCount 重试次数
     * @return 邮箱品牌列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailBrand> selectByRetryCountGreaterThan(@Param("retryCount") Integer retryCount);

    /**
     * 忽略租户，更新域名区域/重试次数/海外重试开关
     *
     * @param id                      邮箱品牌ID
     * @param newRegion               新区域
     * @param newRetryCount           新重试次数
     * @param newOverseasRetryEnabled 海外重试开关
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateMailServerRegion(@Param("id") Long id,
                               @Param("newRegion") String newRegion,
                               @Param("newRetryCount") Integer newRetryCount,
                               @Param("newOverseasRetryEnabled") int newOverseasRetryEnabled);

}

