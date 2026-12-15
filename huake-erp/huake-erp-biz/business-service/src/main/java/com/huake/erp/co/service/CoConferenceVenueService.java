package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoConferenceProfileMapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoConferenceProfile;
import com.huake.erp.co.vo.req.CoConferenceSettingReqVo;
import com.huake.erp.co.vo.req.CoConferenceVenueUpsertVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-02
 */
@Service
public class CoConferenceVenueService extends ServiceImpl<CoConferenceProfileMapper, CoConferenceProfile> {

    /**
     * 会议管理服务
     */
    @Resource
    private CoConferenceMgtService conferenceMgtService;


    /**
     * 新增
     *
     * @param upsertVo 信息参数
     * @return 是否成功
     */
    public BaseResult<Integer> insert(CoConferenceVenueUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<CoConferenceProfile> profiles = list(new LambdaQueryWrapper<CoConferenceProfile>()
                .eq(CoConferenceProfile::getInfoName, upsertVo.getInfoName())
                .eq(CoConferenceProfile::getInfoType, NumberConstants.ONE)
                .eq(CoConferenceProfile::getOrgId, user.getOrgId()));
        if (CollUtil.isNotEmpty(profiles)) {
            return BaseResult.ofFail(CoErrorCode.NAME_ALREADY_EXISTS);
        }

        CoConferenceProfile profile = new CoConferenceProfile();
        BeanUtils.copyProperties(upsertVo, profile);
        profile.setInfoType(NumberConstants.ONE);
        profile.setCreateName(user.getRealName());
        profile.setOrgId(user.getOrgId());
        save(profile);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除
     *
     * @param ids 信息id
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_TO_DELETE);
        }
        // 校验是否引用了
//        long count = conferenceMgtService.count(new LambdaQueryWrapper<CoConferenceBaseInfo>()
//                .in(CoConferenceBaseInfo::getConferencePlace, ids));
//        if (count > 0) {
//            return BaseResult.ofFail(CoErrorCode.MT_SELECTED_DATA_CONTAINS_REFERENCED);
//        }

        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改
     *
     * @param id       信息id
     * @param upsertVo 信息
     * @return 是否成功
     */
    public BaseResult<Integer> edit(Long id, CoConferenceVenueUpsertVo upsertVo) {
        CoConferenceProfile pr = getById(id);
        if (ObjectUtil.isNull(pr)) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_NOT_EXIST);
        }

        List<CoConferenceProfile> profiles = list(new LambdaQueryWrapper<CoConferenceProfile>()
                .eq(CoConferenceProfile::getInfoName, upsertVo.getInfoName())
                .eq(CoConferenceProfile::getInfoType, NumberConstants.ONE)
                .eq(CoConferenceProfile::getOrgId, pr.getOrgId())
                .ne(CoConferenceProfile::getId, id));
        if (CollUtil.isNotEmpty(profiles)) {
            return BaseResult.ofFail(CoErrorCode.NAME_ALREADY_EXISTS);
        }

        update(new LambdaUpdateWrapper<CoConferenceProfile>()
                .set(CoConferenceProfile::getInfoName, upsertVo.getInfoName())
                .set(CoConferenceProfile::getSeatingCapacity, upsertVo.getSeatingCapacity())
                .set(CoConferenceProfile::getEquipment, upsertVo.getEquipment())
                .eq(CoConferenceProfile::getId, id));
        return BaseResult.ofSuccess();
    }

    public BaseResult<Integer> updateStatus(Long id, Boolean enable) {
        CoConferenceProfile pr = getById(id);
        if (ObjectUtil.isNull(pr)) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_NOT_EXIST);
        }
        update(new LambdaUpdateWrapper<CoConferenceProfile>()
                .set(CoConferenceProfile::getEnable, enable)
                .eq(CoConferenceProfile::getId, id));
        return BaseResult.ofSuccess();

    }

    /**
     * 列表
     *
     * @param reqVo
     * @return 是否成功
     */
    public BaseResult<Page<CoConferenceVenueVo>> pageList(CoConferenceSettingReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<CoConferenceVenueVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(user.getOrgId());
        Page<CoConferenceVenueVo> iPage = baseMapper.venuePageList(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 详情
     *
     * @param id 信息id
     * @return 是否成功
     */
    public BaseResult<CoConferenceProfile> findById(Long id) {
        CoConferenceProfile pr = getById(id);
        if (ObjectUtil.isNull(pr) || !Objects.equals(pr.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_NOT_EXIST);
        }

        return BaseResult.ofSuccess(pr);
    }

    public BaseResult<List<SysUser>> creators() {
        return BaseResult.ofSuccess(baseMapper.venueCreators(SecurityUtil.getUser().getOrgId()));
    }

    public BaseResult<Boolean> used(List<Long> ids) {
        List<CoConferenceBaseInfo> coConferenceBaseInfos = conferenceMgtService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<CoConferenceBaseInfo>()
                        .in(CoConferenceBaseInfo::getConferencePlace, ids)
                        .eq(CoConferenceBaseInfo::getOrgId, SecurityUtil.getUser().getOrgId()));
        return BaseResult.ofSuccess(CollUtil.isEmpty(coConferenceBaseInfos) ? Boolean.FALSE : Boolean.TRUE);
    }

    public List<CoConferenceVenueVo> selectAvailableVenueByOrgId(Long orgId) {
        return baseMapper.selectAvailableVenueByOrgId(orgId);
    }
}
