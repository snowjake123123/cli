package com.huake.erp.edm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmSignatureMapper;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.entity.EdmSignature;
import com.huake.erp.model.edm.vo.EdmSignaturePageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

@Service
public class EdmSignatureService extends ServiceImpl<EdmSignatureMapper, EdmSignature> {

    @Resource
    private EdmSignatureMapper edmSignatureMapper;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    public Page<EdmSignature> getPage(EdmSignaturePageVo edmSignaturePageVo) {
        Page<EdmMailAccount> page = new Page<>(edmSignaturePageVo.getPageNum(), edmSignaturePageVo.getPageSize());
        return edmSignatureMapper.getPage(page, edmSignaturePageVo);
    }


    /**
     * 新增edm签名
     *
     * @param edmSignature edm签名
     * @return #{@link EdmSignature}
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmSignature> insert(EdmSignature edmSignature) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (checkEdmSignatureName(edmSignature, user.getUserId())) {
            throw new ServiceException(EdmErrorCode.E69830);
        }
        Long orgId = user.getOrgId();
        edmSignature.setOrgId(orgId);
        edmSignatureMapper.insert(edmSignature);
        // 绑定签名图片信息
        sysFileService.updateFileRelated(edmSignature.getFileReq(), edmSignature.getId());
        return BaseResult.ofSuccess(edmSignature);
    }

    public BaseResult<EdmSignature> getEdmSignatureById(Long id) {
        EdmSignature edmSignature = baseMapper.selectById(id);
        // 签名属于其它组织时按无数据处理
        if (Objects.isNull(edmSignature) || !Objects.equals(edmSignature.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        edmSignature.setFileResp(fileRelatedSearchService.getFullFileByObjId(id));
        return BaseResult.ofSuccess(edmSignature);
    }


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmSignature> updateEdmSignatureById(EdmSignature edmSignatureVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (checkEdmSignatureName(edmSignatureVo, user.getUserId())) {
            throw new ServiceException(EdmErrorCode.E69830);
        }
        EdmSignature edmSignature = getById(edmSignatureVo.getId());
        if (Objects.isNull(edmSignature)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        baseMapper.updateById(edmSignatureVo);
        // 绑定签名图片信息
        sysFileService.updateFileRelated(edmSignature.getFileReq());
        return BaseResult.ofSuccess(edmSignatureVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<EdmSignature> lqw = new LambdaUpdateWrapper<>();
        lqw.set(EdmSignature::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(ids), EdmSignature::getId, ids);
        int delete = baseMapper.update(lqw);
        // 删除附件关系
        sysFileService.deleteFileByObjIds(ids);
        return BaseResult.ofSuccess(delete);
    }

    /**
     * @return {@link List }<{@link EdmSignature }>
     */
    public List<EdmSignature> listByUserId() {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<EdmSignature> lqw = new LambdaQueryWrapper<>();
        lqw.eq(EdmSignature::getCreateBy, user.getUserId())
                .eq(EdmSignature::getOrgId, user.getOrgId());
        return list(lqw);
    }

    /**
     * 校验签名名称是否重复
     *
     * @param edmSignatureVo 签名对象
     * @return boolean
     */
    private boolean checkEdmSignatureName(EdmSignature edmSignatureVo, Long userId) {
        LambdaQueryWrapper<EdmSignature> lambdaUpdateWrapper = new LambdaQueryWrapper<EdmSignature>()
                .eq(EdmSignature::getCreateBy, userId)
                .eq(EdmSignature::getName, edmSignatureVo.getName())
                .ne(Objects.nonNull(edmSignatureVo.getId()), EdmSignature::getId, edmSignatureVo.getId());
        return baseMapper.selectCount(lambdaUpdateWrapper) > 0;
    }

}
