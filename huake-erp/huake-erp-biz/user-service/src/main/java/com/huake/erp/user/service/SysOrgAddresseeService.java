package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysOrgAddresseeMapper;
import com.huake.erp.user.entity.SysOrgAddressee;
import com.huake.erp.user.vo.req.OrgAddresseeEditDataVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.framework.AopContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 收件信息表(SysOrgAddressee)表服务实现类
 *
 * @author kimi
 * @since 2023-03-22
 */
@Service
@Slf4j
public class SysOrgAddresseeService extends ServiceImpl<SysOrgAddresseeMapper, SysOrgAddressee> {
    /**
     * 批量修改
     *
     * @param datas 联系人集合
     * @param orgId orgId
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBatch(Long orgId, @Validated List<SysOrgAddressee> datas) {
        log.info("updateBatch OrgAddressee, orgId:{}", orgId);
        List<SysOrgAddressee> oldDatas = getList(CollUtil.toList(orgId)).getData();
        List<Long> upIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(datas)) {
            List<SysOrgAddressee> insertDatas = datas.stream().filter(d -> Objects.isNull(d.getId())
                            || Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveAll(orgId, insertDatas);
            }
            List<SysOrgAddressee> updateDatas = datas.stream().filter(d -> Objects.nonNull(d.getId())
                            && !Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    OrgAddresseeEditDataVo editDataVo = new OrgAddresseeEditDataVo();
                    BeanUtil.copyProperties(u, editDataVo);
                    editDataVo.setIsDefault(DefaultStatusEnum.getValueByKey(u.getIsDefault()));
                    ((SysOrgAddresseeService) AopContext.currentProxy()).update(u, editDataVo);
                    upIds.add(u.getId());
                });
            }
        }
        List<Long> oldIds = oldDatas.stream().map(SysOrgAddressee::getId).toList();
        deleteAndCheck(CollUtil.isNotEmpty(oldIds), oldIds, upIds);

    }

    private void deleteAndCheck(boolean oldExist, List<Long> oldIds, List<Long> updIds) {
        log.info("deleteAndCheck oldExist:{}", oldExist);
        // 存在需要操作的数据
        if (oldExist) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    oldIds.stream().filter(o -> CollUtil.isEmpty(updIds) || !updIds.contains(o)).toList();
            if (CollUtil.isNotEmpty(removeIds)) {
                delete(removeIds);
            }
        }
    }

    /**
     * 批量新增数据
     *
     * @param insertDatas 联系人集合
     * @param orgId       orgId
     */
    public void saveAll(Long orgId, List<SysOrgAddressee> insertDatas) {
        log.info("saveAll OrgAddressee, orgId:{}", orgId);
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        insertDatas.forEach(addressee -> {
            addressee.setOrgId(orgId);
            addressee.setId(IdWorker.getId());
            addressee.setTenantId(loginUser.getTenantId());
            addressee.setOrgId(loginUser.getOrgId());
            addressee.setCreateTime(new Date());
            addressee.setCreateBy(loginUser.getUserId());
            addressee.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        });
        baseMapper.insertAll(insertDatas);
    }

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<SysOrgAddressee> queryById(Long id) {
        log.info("queryById id:{}", id);
        SysOrgAddressee addressee = baseMapper.selectById(id);
        return BaseResult.ofSuccess(addressee);
    }


    /**
     * 根据企业id集合查收件人列表
     *
     * @param orgIds 企业id集合
     * @return 查询结果
     */
    public BaseResult<List<SysOrgAddressee>> getList(List<Long> orgIds) {
        return BaseResult.ofSuccess(getListData(orgIds));
    }

    /**
     * 根据企业id集合查收件人列表
     *
     * @param orgIds 企业id集合
     * @return 查询结果
     */
    public List<SysOrgAddressee> getListData(List<Long> orgIds) {
        log.info("getList orgIds:{}", orgIds);
        if (CollUtil.isEmpty(orgIds)) {
            orgIds.add(SecurityUtil.getUser().getOrgId());
        }
        return list(new LambdaQueryWrapper<SysOrgAddressee>().in(SysOrgAddressee::getOrgId, orgIds));
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public OrgAddresseeEditDataVo getEditData(Long id) {
        List<OrgAddresseeEditDataVo> editBase = getEditData(CollUtil.toList(id));
        if (CollUtil.isEmpty(editBase)) {
            return null;
        }
        return editBase.get(0);
    }

    /**
     * 反射调用，勿删
     */
    public List<OrgAddresseeEditDataVo> getEditData(List<Long> idList) {
        List<SysOrgAddressee> addresseeList = baseMapper.selectByIds(idList);
        return CollUtil.trans(addresseeList, a -> {
            OrgAddresseeEditDataVo editDataVo = new OrgAddresseeEditDataVo();
            BeanUtil.copyProperties(a, editDataVo);
            editDataVo.setIsDefault(DefaultStatusEnum.getValueByKey(a.getIsDefault()));
            editDataVo.setIsDefaultPair(KeyValuePair.of(a.getIsDefault(), editDataVo.getIsDefault()));
            return editDataVo;
        }).stream().toList();
    }

    /**
     * 新增数据
     *
     * @param sysOrgAddresseeVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(SysOrgAddressee sysOrgAddresseeVo) {
        log.info("insert SysOrgAddressee, sysOrgAddresseeVo:{}", sysOrgAddresseeVo);
        //校验合法性
        if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(sysOrgAddresseeVo.getIsDefault()))) {
            return BaseResult.ofFail(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        SysOrgAddressee addressee = new SysOrgAddressee();
        BeanUtil.copyProperties(sysOrgAddresseeVo, addressee);
        addressee.setId(IdWorker.getId());
        //判断是否为默认，0默认1不默认
        if (Objects.equals(sysOrgAddresseeVo.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
            //将原有默认改为非默认
            updateOtherNotDefault(addressee.getOrgId());
        }
        return BaseResult.ofSuccess(baseMapper.insert(addressee));
    }

    /**
     * 将原有默认改为非默认
     */
    public void updateOtherNotDefault(Long id) {
        LambdaUpdateWrapper<SysOrgAddressee> luw = new LambdaUpdateWrapper<>();
        luw.eq(SysOrgAddressee::getIsDefault, DefaultStatusEnum.THE_DEFAULT.getKey())
                .eq(SysOrgAddressee::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysOrgAddressee::getOrgId, id);
        luw.set(SysOrgAddressee::getIsDefault, DefaultStatusEnum.NOT_DEFAULT.getKey());
        baseMapper.update(luw);
    }

    /**
     * 修改数据
     *
     * @param orgAddressee 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = OrgAddresseeEditDataVo.class,
            tablePreFix = TablePreFixEnum.ORG, keyPreFix = RedisCachePreFixEnum.ADDRESSEE,
            beanClass = SysOrgAddresseeService.class, method = "getEditData")
    public BaseResult<Object> update(SysOrgAddressee orgAddressee, OrgAddresseeEditDataVo editDataVo) {
        log.info("update SysOrgAddressee, orgAddressee:{}", orgAddressee);
        //校验合法性
        if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(orgAddressee.getIsDefault()))) {
            return BaseResult.ofFail(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        //判断是否为默认，0默认1不默认
        if (Objects.equals(orgAddressee.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
            //将原有默认改为非默认
            updateOtherNotDefault(orgAddressee.getOrgId());
        }
        SysOrgAddressee addressee = getById(orgAddressee.getId());
        if (Objects.isNull(addressee) || addressee.getDeleteFlag().equals(NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.ORG_ADDRESSEE_NOT_EXIST);
        }
        BeanUtil.copyProperties(orgAddressee, addressee);
        baseMapper.updateById(addressee);
        return BaseResult.ofSuccess(editDataVo);
    }

    /**
     * 逻辑删除收件人
     *
     * @param ids 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> ids) {
        log.info("OrgAddressee delete ids:{}", ids);
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<SysOrgAddressee> luw = new LambdaUpdateWrapper<>();
        luw.in(SysOrgAddressee::getId, ids)
                .set(SysOrgAddressee::getDeleteFlag, NormalDeleteEnum.DELETED.getKey());
        return BaseResult.ofSuccess(baseMapper.update(luw));
    }

    /**
     * 逻辑删除收件人
     *
     * @param orgIds 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> deleteByOrgIds(List<Long> orgIds) {
        if (CollUtil.isEmpty(orgIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<SysOrgAddressee> luw = new LambdaUpdateWrapper<>();
        luw.in(SysOrgAddressee::getOrgId, orgIds)
                .set(SysOrgAddressee::getDeleteFlag, NormalDeleteEnum.DELETED.getKey());
        return BaseResult.ofSuccess(baseMapper.update(luw));
    }

    /**
     * 批量插入数据
     *
     * @param orgAddressees 实例对象集合
     * @return 是否成功
     */
    public BaseResult<Object> insertAll(List<SysOrgAddressee> orgAddressees) {
        if (CollUtil.isEmpty(orgAddressees)) {
            return BaseResult.ofSuccess();
        }
        List<SysOrgAddressee> orgAddresseeList = new ArrayList<>();
        for (SysOrgAddressee orgAddressee : orgAddressees) {
            //校验合法性
            if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(orgAddressee.getIsDefault()))) {
                throw new ServiceException(CommonErrorCode.DEFAULT_STATUS_INVALID);
            }
            orgAddressee.setId(IdWorker.getId());
            //判断是否为默认，0默认1不默认
            if (Objects.equals(orgAddressee.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
                //将原有默认改为非默认
                updateOtherNotDefault(orgAddressee.getOrgId());
            }
            orgAddressee.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            orgAddresseeList.add(orgAddressee);
        }
        return BaseResult.ofSuccess(baseMapper.insertAll(orgAddresseeList));
    }
}
