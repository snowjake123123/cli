package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.system.dao.VersionNumberMapper;
import com.huake.erp.system.manage.VersionNumber;
import com.huake.erp.system.manage.VersionNumberPageVo;
import com.huake.erp.system.manage.VersionNumberRespVo;
import com.huake.erp.user.service.SysUserService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * (VersionNumber)表服务实现类
 *
 * @author makejava
 * @since 2024-09-24
 */
@Service
public class VersionNumberService extends ServiceImpl<VersionNumberMapper, VersionNumber>
        implements IService<VersionNumber> {
    @Resource
    private SysUserService userService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<VersionNumberRespVo> getVersionNumberById(Long id) {
        VersionNumberPageVo versionNumberVo = new VersionNumberPageVo();
        versionNumberVo.setId(id);
        List<VersionNumber> versionNumber = baseMapper.getVersionNumberList(versionNumberVo);
        if (Objects.isNull(versionNumber) || versionNumber.size() == 0) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        VersionNumberRespVo result = new VersionNumberRespVo();
        BeanUtil.copyProperties(versionNumber.get(0), result);
        List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(Collections.singletonList(id), 169);
        result.setFileReq(fileResps);
        if (versionNumber.get(0).getCreateBy() != null && userService.getById(versionNumber.get(0).getCreateBy()) != null) {
            result.setCreateName(userService.getById(versionNumber.get(0).getCreateBy()).getRealName());
        }

        return BaseResult.ofSuccess(result);
    }

    /**
     * 分页查询
     *
     * @param versionNumber 筛选条件
     * @return 查询结果
     */

    public BaseResult<List<VersionNumber>> getVersionNumberByList(VersionNumberPageVo versionNumber) {
        return BaseResult.ofSuccess(baseMapper.getVersionNumberList(versionNumber));
    }

}
