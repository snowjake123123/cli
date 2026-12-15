package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.dto.SaveBatchMailBrandOrgDto;
import com.huake.erp.mail.dao.MailBrandMapper;
import com.huake.erp.mail.entity.MailBrand;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.MailBrandVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 邮箱品牌信息表(MailBrand)表服务实现类
 *
 * @author sunxk
 * @since 2023-02-03
 */
@Service
public class MailBrandService extends ServiceImpl<MailBrandMapper, MailBrand> {

    @Resource
    private MailBrandMapper mailBrandMapper;

    @Resource
    private MailAccountCacheService mailAccountCacheService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<MailBrandVo> queryById(Long id) {
        MailBrandVo brandVo = getMailBrandVo(id);
        return BaseResult.ofSuccess(brandVo);
    }

    /**
     * 查询邮箱品牌详情
     *
     * @param id 品牌ID
     */
    public MailBrandVo getMailBrandVo(Long id) {
        MailBrandVo brandVo = mailBrandMapper.queryById(id);
        if (null == brandVo) {
            throw new ServiceException(MailErrorCode.MAIL_BRAND_NO_EXIST);
        }
        return brandVo;
    }

    /**
     * 分页查询
     *
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailBrandVo>> getPage(PageVO pageVO) {
        int pageNum = pageVO.getPageNum();
        int pageSize = pageVO.getPageSize();
        Page<MailBrandVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        pageVO.setOrgId(user.getOrgId());
        page = mailBrandMapper.getPage(page, pageVO);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 列表查询
     *
     * @param keywordVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<MailBrandVo>> getList(KeywordVo keywordVo) {
        keywordVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(mailBrandMapper.getList(keywordVo));
    }


    /**
     * 新增数据
     *
     * @param mailBrand 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> insert(MailBrand mailBrand) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验邮箱品牌是否存在
        if (Boolean.FALSE.equals(checkName(mailBrand))) {
            return BaseResult.ofFail(MailErrorCode.MAIL_BRAND_EXIST);
        }
        // 默认 非默认邮箱品牌
        mailBrand.setIsDefault(NormalDeleteEnum.DELETED.getKey());
        mailBrand.setOrgId(user.getOrgId());
        mailBrandMapper.insert(mailBrand);
        return BaseResult.ofSuccess(mailBrand);
    }

    private Boolean checkName(MailBrand mailBrand) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<MailBrand>()
                .eq(MailBrand::getBrandName, mailBrand.getBrandName())
                .eq(MailBrand::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(MailBrand::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(MailBrand::getId, mailBrand.getId()));
        return count <= 0;
    }

    /**
     * 修改数据
     *
     * @param mailBrand 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(MailBrand mailBrand) {
        MailBrand brand = baseMapper.selectById(mailBrand.getId());
        if (Objects.isNull(brand)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_BRAND_NO_EXIST);
        }
        if (mailAccountInfoService.selectByMailBrandIds(Lists.newArrayList(mailBrand.getId())) > 0) {
            return BaseResult.ofFail(MailErrorCode.MAIL_BRAND_IN_USE);
        }
        if (!checkName(mailBrand)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_BRAND_EXIST);
        }
        BeanUtil.copyProperties(mailBrand, brand);
        mailBrandMapper.updateById(brand);
        // 邮箱品牌修改成功后 清除该品牌关联的所有邮箱账号缓存信息
        mailAccountCacheService.delMailBrandAccountCache(mailBrand.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    public BaseResult<Integer> deleteByIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        if (mailAccountInfoService.selectByMailBrandIds(idList) > 0) {
            return BaseResult.ofFail(MailErrorCode.MAIL_BRAND_IN_USE);
        }
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }


    /**
     * 设置默认邮箱
     *
     * @param id 主键
     * @return 是否成功
     */
    public BaseResult<Object> setDefault(Long id) {
        MailBrandVo brandVo = queryById(id).getData();
        if (Objects.equals(NormalDeleteEnum.NORMAL.getKey(), brandVo.getIsDefault())) {
            return BaseResult.ofSuccess();
        }
        baseMapper.updateDefaultMailBrand(id, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 批量保存邮箱品牌
     *
     * @param reqDto 请求参数
     * @return 保存结果
     */
    public int saveBatchMailBrandOrg(SaveBatchMailBrandOrgDto reqDto) {
        if (CollUtil.isEmpty(reqDto.getMailBrands())) {
            return 0;
        }
        List<MailBrand> mailBrands = reqDto.getMailBrands().stream().map(dto -> {
            MailBrand mailBrand = new MailBrand();
            BeanUtil.copyProperties(dto, mailBrand);
            return mailBrand;
        }).collect(java.util.stream.Collectors.toList());
        return mailBrandMapper.saveBatchMailBrandOrg(mailBrands);
    }

    /**
     * 根据重试次数查询邮箱品牌列表
     *
     * @param retryCount 重试次数
     * @return 邮箱品牌列表
     */
    public List<MailBrand> getListByRetryCountGreaterThan(Integer retryCount) {
        return mailBrandMapper.selectByRetryCountGreaterThan(retryCount);
    }


    public void updateMailServerRegion(Long id, String newRegion, Integer newRetryCount, int newOverseasRetryEnabled) {
        mailBrandMapper.updateMailServerRegion(id, newRegion, newRetryCount, newOverseasRetryEnabled);
    }
}
