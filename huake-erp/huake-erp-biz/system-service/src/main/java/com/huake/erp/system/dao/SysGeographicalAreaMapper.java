package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysGeographicalProvince;
import com.huake.erp.model.system.dto.SysGeographicalMatchDto;
import com.huake.erp.model.system.vo.req.SysGeographicalAreaReqVo;
import com.huake.erp.model.system.vo.resp.SysCountryTimeZoneVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaChineseStatesVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaDetailVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaTreeVo;
import com.huake.erp.model.system.vo.resp.SysGeographicalAreaVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2023-01-05
 */
@Mapper
public interface SysGeographicalAreaMapper extends BaseMapper<SysGeographicalArea> {


    /**
     * 地理区域
     *
     * @return 地理区域树状结构
     */
    List<SysGeographicalAreaTreeVo> treeInfo();

    /**
     * 地理区域
     *
     * @return 地理区域树状结构
     */
    Page<SysGeographicalAreaVo> areaList(@Param("areaReqVo") SysGeographicalAreaReqVo areaReqVo,
                                         Page<SysGeographicalArea> page);


    /**
     * 地理区域详情
     *
     * @param id 区域id
     * @return 区域详情
     */
    SysGeographicalAreaDetailVo areaDetail(@Param("id") Long id);

    /**
     * 中国的国家地区
     *
     * @return 中国的国家地区
     */
    SysGeographicalAreaChineseStatesVo chineseStates();


    /**
     * 时区下拉列表
     *
     * @return 时区列表
     */
    List<DownListVo> timeZone();

    /**
     * 时区code
     *
     * @param id 时区id
     * @return 时区code
     */
    String timeZoneCode(@Param("id") Long id);

    /**
     * 区域列表
     *
     * @return 区域下拉列表
     */
    List<DownListVo> continents();

    /**
     * 区域列表
     *
     * @return 区域下拉列表
     */
    List<DownInfoListVo> getAllContinents();

    /**
     * 国家列表
     *
     * @param id      区域id
     * @param keyword 关键词模糊搜索
     * @return 国家下拉列表
     */
    List<DownListVo> countries(@Param("id") Long id, @Param("keyword") String keyword);

    /**
     * 获取国家信息
     *
     * @return 国家信息
     */
    List<SysGeographicalCountry> allCountry();

    /**
     * 获取所有国家数据
     *
     * @param keyword 关键词模糊搜索
     * @return 所有国家数据
     */
    List<DownInfoListVo> getAllCountries(@Param("keyword") String keyword);

    /**
     * 省州下拉列表
     *
     * @param id      国家id
     * @param keyword 关键词模糊搜索
     * @return 省州下拉列表
     */
    List<DownListVo> states(@Param("id") Long id, @Param("keyword") String keyword);

    /**
     * 省州下拉列表
     *
     * @param id      国家id
     * @param keyword 关键词模糊搜索
     * @return 省州下拉列表
     */
    List<DownInfoListVo> getStates(@Param("id") Long id, @Param("keyword") String keyword);

    /**
     * 城市列表
     *
     * @param id 分类id
     * @return 城市列表
     */
    List<DownListVo> cities(@Param("id") Long id, @Param("keyword") String keyword);

    Page<DownListVo> cities(@Param("id") Long id, @Param("keyword") String keyword, Page<DownListVo> page);

    String localTime(@Param("localTimeZone") String localTimeZone, @Param("targetTimeZone") String targetTimeZone);

    /**
     * 根据国家id获取国家名称
     *
     * @param countryId 国家id
     * @return 国家名称
     */
    String selectCountryNameByCountryId(@Param("countryId") Long countryId);

    List<SysGeographicalArea> selectAllCity();

    List<SysGeographicalProvince> selectAllProvince();

    /**
     * 按名称匹配国家
     *
     * @param countryName 国家名称或编码
     * @return 国家匹配结果
     */
    SysGeographicalMatchDto selectCountryMatchByName(@Param("countryName") String countryName);

    /**
     * 按名称匹配省州
     *
     * @param provinceName 省州名称
     * @param countryId    国家ID，可为空
     * @return 省州匹配结果
     */
    SysGeographicalMatchDto selectProvinceMatchByName(@Param("provinceName") String provinceName,
                                                      @Param("countryId") Long countryId);

    /**
     * 按名称匹配城市
     *
     * @param cityName  城市名称
     * @param provinceId 省州ID，可为空
     * @param countryId 国家ID，可为空
     * @return 城市匹配结果
     */
    SysGeographicalMatchDto selectCityMatchByName(@Param("cityName") String cityName,
                                                  @Param("provinceId") Long provinceId,
                                                  @Param("countryId") Long countryId);

    /**
     * 国家时区下拉列表
     *
     * @return 时区列表
     */
    List<SysCountryTimeZoneVo> countryTimeZone();

    /**
     * 批量查询国家列表信息
     *
     * @return 国家列表
     */
    List<SysCountryTimeZoneVo> getCountryByIds(@Param("countryIds") List<Long> countryIds);
}
