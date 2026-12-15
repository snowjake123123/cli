package com.huake.erp.system.service;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysGeographicalProvince;
import com.huake.erp.model.system.dto.SysGeographicalMatchDto;
import com.huake.erp.model.system.vo.req.SysCommonSelVo;
import com.huake.erp.model.system.vo.req.SysGeographicalAreaReqVo;
import com.huake.erp.model.system.vo.resp.SysCountryTimeZoneVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaChineseStatesVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaDetailVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaTreeVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaVo;
import com.huake.erp.system.dao.SysGeographicalAreaMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author jiangzc
 * @since 2023-01-04
 */
@Service
@Slf4j
public class SysGeographicalAreaService extends ServiceImpl<SysGeographicalAreaMapper, SysGeographicalArea> {


    /**
     * 地理区域
     *
     * @return 地理区域树状结构
     */
    public List<SysGeographicalAreaTreeVo> treeList() {
        return baseMapper.treeInfo();
    }

    /**
     * 国家地区列表
     *
     * @return 国家地区列表
     */
    public Page<SysGeographicalAreaVo> areaList(SysGeographicalAreaReqVo areaReqVo) {
        if (ObjectUtil.isNull(areaReqVo.getTierId()) && ObjectUtil.isNull(areaReqVo.getCountryId())
                && CharSequenceUtil.isBlank(areaReqVo.getCityKeyword())) {
            return new Page<>();
        }
        Page<SysGeographicalArea> page = new Page<>(areaReqVo.getPageNum(), areaReqVo.getPageSize());
        return baseMapper.areaList(areaReqVo, page);
    }

    /**
     * 国家地区详情
     *
     * @param id 国家地区id
     * @return 国家地区列表
     */
    public BaseResult<SysGeographicalAreaDetailVo> areaDetail(Long id) {
        return BaseResult.ofSuccess(baseMapper.areaDetail(id));
    }

    /**
     * 中国的国家地区
     *
     * @return 中国的国家地区
     */
    public BaseResult<SysGeographicalAreaChineseStatesVo> chineseStates() {
        return BaseResult.ofSuccess(baseMapper.chineseStates());
    }

    /**
     * 区域下拉列表
     *
     * @return 区域下拉列表
     */
    public List<DownListVo> continents() {
        return baseMapper.continents();
    }

    /**
     * 区域下拉列表
     *
     * @return 区域下拉列表
     */
    public List<DownInfoListVo> getAllContinents() {
        return baseMapper.getAllContinents();
    }

    /**
     * 国家下拉列表
     *
     * @param id      区域id
     * @param keyword 关键词模糊搜索
     * @return 国家下拉列表
     */
    public BaseResult<List<DownListVo>> countries(Long id, String keyword) {
        if (CharSequenceUtil.isNotBlank(keyword)) {
            keyword = keyword.trim();
        }
        return BaseResult.ofSuccess(baseMapper.countries(id, keyword));
    }

    /**
     * 获取所有国家信息(客户档案)
     *
     * @return 国家信息
     */
    @Cacheable(cacheNames = "area:country", unless = "#result.isEmpty()")
    public List<SysGeographicalCountry> allCountry() {
        return baseMapper.allCountry();
    }

    /**
     * 获取所有省州信息
     *
     * @return 省州信息
     */
    @Cacheable(cacheNames = "area:province", unless = "#result.isEmpty()")
    public List<SysGeographicalProvince> allProvince() {
        return baseMapper.selectAllProvince();
    }

    /**
     * 获取所有城市信息
     *
     * @return 城市信息
     */
    @Cacheable(cacheNames = "area:city", unless = "#result.isEmpty()")
    public List<SysGeographicalArea> allCity() {
        return baseMapper.selectAllCity();
    }

    /**
     * 按名称匹配国家
     *
     * @param countryName 国家名称或编码
     * @return 国家匹配结果
     */
    public SysGeographicalMatchDto matchCountryByName(String countryName) {
        if (StringUtils.isBlank(countryName)) {
            return null;
        }
        return baseMapper.selectCountryMatchByName(StringUtils.trim(countryName));
    }

    /**
     * 按名称匹配省州
     *
     * @param provinceName 省州名称
     * @param countryId    国家ID
     * @return 省州匹配结果
     */
    public SysGeographicalMatchDto matchProvinceByName(String provinceName, Long countryId) {
        if (StringUtils.isBlank(provinceName)) {
            return null;
        }
        return baseMapper.selectProvinceMatchByName(StringUtils.trim(provinceName), countryId);
    }

    /**
     * 按名称匹配城市
     *
     * @param cityName   城市名称
     * @param provinceId 省州ID
     * @param countryId  国家ID
     * @return 城市匹配结果
     */
    public SysGeographicalMatchDto matchCityByName(String cityName, Long provinceId, Long countryId) {
        if (StringUtils.isBlank(cityName)) {
            return null;
        }
        return baseMapper.selectCityMatchByName(StringUtils.trim(cityName), provinceId, countryId);
    }

    /**
     * 获取所有国家信息 (业务单据)
     *
     * @return 国家信息
     */
    public BaseResult<List<DownInfoListVo>> getAllCountries(String keyword) {
        if (CharSequenceUtil.isNotBlank(keyword)) {
            keyword = keyword.trim();
        }
        return BaseResult.ofSuccess(baseMapper.getAllCountries(keyword));
    }

    /**
     * 省州下拉列表
     *
     * @param id      国家id
     * @param keyword 关键词模糊搜索
     * @return 省州下拉列表
     */
    public BaseResult<List<DownInfoListVo>> states(Long id, String keyword) {
        if (CharSequenceUtil.isNotBlank(keyword)) {
            keyword = keyword.trim();
        }
        return BaseResult.ofSuccess(baseMapper.getStates(id, keyword));
    }

    public BaseResult<List<DownListVo>> cities(Long id, String keyword) {
        if (CharSequenceUtil.isNotBlank(keyword)) {
            keyword = keyword.trim();
        }
        return BaseResult.ofSuccess(baseMapper.cities(id, keyword));
    }

    public BaseResult<Page<DownListVo>> citiesPage(SysCommonSelVo reqVo) {
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            reqVo.setKeyword(reqVo.getKeyword().trim());
        }
        return BaseResult.ofSuccess(baseMapper.cities(reqVo.getId(), reqVo.getKeyword(), new Page<>(reqVo.getPageNum(), reqVo.getPageSize())));
    }

    /**
     * 时区下拉列表
     *
     * @return 时区列表
     */
    public BaseResult<List<DownListVo>> timeZone() {
        return BaseResult.ofSuccess(baseMapper.timeZone());
    }

    /**
     * 新增数据
     *
     * @param area 实体
     * @return 新增结果
     */
    public BaseResult<Integer> insert(SysGeographicalArea area) {
        //校验，同一省下不能有同名市名
        List<DownListVo> cities = baseMapper.cities(area.getStateId(), null);
        List<String> collect = cities.stream().map(DownListVo::getValue).toList();
        if (collect.contains(area.getCname())) {
            return BaseResult.ofFail(AdminErrorCode.REGIONAL_INFORMATION_ALREADY_EXISTS);
        }
        String firstLetter = PinyinUtil.getFirstLetter(area.getCname(), "").toUpperCase();
        area.setCodeFull(firstLetter);
        area.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        area.setCreateBy(SecurityUtil.getUser().getUserId());
        area.setCreateTime(new Date());
        return BaseResult.ofSuccess(baseMapper.insert(area));
    }

    /**
     * 编辑地理区域
     *
     * @param area 对象
     * @return 编辑成功个个数
     */
    public BaseResult<Integer> update(SysGeographicalArea area) {
        //校验信息
        SysGeographicalArea sysGeographicalArea = baseMapper.selectById(area.getId());
        if (Objects.isNull(sysGeographicalArea)) {
            return BaseResult.ofFail(AdminErrorCode.REGIONAL_INFORMATION_DOES_NOT_EXIST);
        }

        area.setUpdateBy(SecurityUtil.getUser().getUserId());
        area.setUpdateTime(new Date());
        return BaseResult.ofSuccess(baseMapper.updateById(area));
    }

    /**
     * 删除地理区域
     *
     * @param idList 地理区域 id集合
     * @return 删除个数
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }

    /**
     * 当地时间
     *
     * @param id 城市id
     * @return 当地时间
     */
    public BaseResult<String> localTime(Long id) {
        SysGeographicalArea sysGeographicalArea = baseMapper.selectById(id);
        if (Objects.isNull(sysGeographicalArea)) {
            return BaseResult.ofFail(AdminErrorCode.REGIONAL_INFORMATION_DOES_NOT_EXIST);
        }

        String zoneCode = baseMapper.timeZoneCode(sysGeographicalArea.getTimeZone());
        if (StringUtils.isBlank(zoneCode) || !zoneCode.contains("UTC")) {
            return BaseResult.ofSuccess();
        }
        String[] utcs = zoneCode.split("UTC");
        String targetTimeZone = utcs[utcs.length - 1];

        SimpleDateFormat format = new SimpleDateFormat("XXX");
        String localTimeZone = format.format(new Date());

        return BaseResult.ofSuccess(baseMapper.localTime(localTimeZone, targetTimeZone));
    }

    /**
     * 根据国家id获取国家名称
     *
     * @param countryId 国家id
     * @return 国家名称
     */
    public String getCountryNameByCountryId(Long countryId) {
        if (Objects.isNull(countryId)) {
            return StringUtils.EMPTY;
        }

        return baseMapper.selectCountryNameByCountryId(countryId);
    }

    /**
     * 国家时区下拉列表
     *
     * @return 时区列表
     */
    public BaseResult<List<SysCountryTimeZoneVo>> countryTimeZone() {
        return BaseResult.ofSuccess(baseMapper.countryTimeZone());
    }

    /**
     * 批量查询国家列表信息
     *
     * @return 国家列表
     */
    public List<SysCountryTimeZoneVo> getCountryByIds(List<Long> ids) {
        return baseMapper.getCountryByIds(ids);
    }


}
