package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.api.dto.MailBrandDto;
import com.huake.erp.mail.api.dto.SaveBatchMailBrandOrgDto;
import com.huake.erp.mail.api.feign.RemoteMailBrandService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.dao.MMailBrandMapper;
import com.huake.erp.user.entity.MMailBrand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;

/**
 * 邮箱内置数据服务
 *
 * @author kimi
 * @since 2023-09-02
 */
@Service
@Slf4j
public class MMailBrandService extends ServiceImpl<MMailBrandMapper, MMailBrand> {

    @Resource
    private RemoteMailBrandService remoteMailBrandService;


    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public MMailBrand queryById(Long id) {
        MMailBrand brand = baseMapper.queryById(id);
        if (null == brand) {
            throw new ServiceException(EdmErrorCode.MAIL_SETTING_NO_EXIST);
        }
        return brand;
    }

    /**
     * 分页查询
     *
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    public Page<MMailBrand> getPage(PageVO pageVO) {
        int pageNum = pageVO.getPageNum();
        int pageSize = pageVO.getPageSize();
        return baseMapper.getPage(new Page<>(pageNum, pageSize), pageVO);
    }

    /**
     * 列表查询
     *
     * @param keywordVo 筛选条件
     * @return 查询结果
     */
    public List<MMailBrand> getList(KeywordVo keywordVo) {
        return baseMapper.getList(keywordVo);
    }

    public Long getNameCount(String brandName, Long id) {
        return baseMapper.getNameCount(brandName, id);
    }

    /**
     * 新增数据
     *
     * @param mailBrand 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> insert(MMailBrand mailBrand) {
        // 校验邮箱品牌是否存在
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<MMailBrand>()
                .eq(MMailBrand::getBrandName, mailBrand.getBrandName())
                .eq(MMailBrand::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (count > 0) {
            return BaseResult.ofFail(EdmErrorCode.MAIL_BRAND_EXIST);
        }
        // 默认 非默认邮箱品牌
        mailBrand.setIsDefault(NormalDeleteEnum.DELETED.getKey());
        baseMapper.insert(mailBrand);
        return BaseResult.ofSuccess(mailBrand);
    }

    /**
     * 修改数据
     *
     * @param mailBrand 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(MMailBrand mailBrand) {
        // 校验邮箱品牌是否存在
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<MMailBrand>()
                .eq(MMailBrand::getBrandName, mailBrand.getBrandName())
                .eq(MMailBrand::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(MMailBrand::getId, mailBrand.getId()));
        if (count > 0) {
            return BaseResult.ofFail(EdmErrorCode.MAIL_BRAND_EXIST);
        }

        MMailBrand brand = super.getById(mailBrand.getId());
        if (brand == null) {
            return BaseResult.ofFail(EdmErrorCode.MAIL_BRAND_NO_EXIST);
        }
        BeanUtil.copyProperties(mailBrand, brand);
        return BaseResult.ofSuccess(baseMapper.updateById(brand));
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
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }

    public void saveBatchMailBrandOrg(Collection<MailBrandDto> trans) {
        SaveBatchMailBrandOrgDto reqDto = new SaveBatchMailBrandOrgDto();
        reqDto.setMailBrands(trans);
        remoteMailBrandService.saveBatchMailBrandOrg(reqDto);
    }

    /**
     * 给公司初始化邮箱品牌
     *
     * @param tenantId 租户id
     * @param orgId    公司id
     */
    public void initMailBrand(Long tenantId, Long orgId) {
        log.info("Initialize the mail brand\n");
        List<MMailBrand> mailBrandList = getList(new KeywordVo());
        if (CollUtil.isEmpty(mailBrandList)) {
            throw new ServiceException(EdmErrorCode.NO_BUILT_IN_EMAIL_BRAND);
        }
        this.saveBatchMailBrandOrg(CollUtil.trans(mailBrandList, m -> {
            MailBrandDto mailBrandDto = new MailBrandDto();
            BeanUtil.copyProperties(m, mailBrandDto);
            mailBrandDto.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
            mailBrandDto.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            mailBrandDto.setOrgId(orgId);
            mailBrandDto.setTenantId(tenantId);
            mailBrandDto.setCreateBy(CommonConstants.SYSTEM_BY);
            mailBrandDto.setId(IdWorker.getId());
            return mailBrandDto;
        }));
    }

}
