package com.huake.erp.system.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.system.enums.CourierCompanyEnum;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyCourierResponse;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyResponse;
import com.kuaidi100.sdk.api.QueryTrack;
import com.kuaidi100.sdk.contant.CompanyConstant;
import com.kuaidi100.sdk.core.IBaseClient;
import com.kuaidi100.sdk.pojo.HttpResult;
import com.kuaidi100.sdk.request.QueryTrackParam;
import com.kuaidi100.sdk.request.QueryTrackReq;
import com.kuaidi100.sdk.response.QueryTrackData;
import com.kuaidi100.sdk.response.QueryTrackPosition;
import com.kuaidi100.sdk.response.QueryTrackResp;
import com.kuaidi100.sdk.response.QueryTrackRouteInfo;
import com.kuaidi100.sdk.utils.SignUtils;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author jiangzc
 * @since 2025-05-13
 */
@Slf4j
public final class ExpressageUtil {

    private static final String QUERY_URL = "https://www.kuaidi100.com/autonumber/auto?num=%s&key=%s";
    private static final String KEY = "qmIdIdhR7104";
    private static final String CUSTOMER = "2D1C479A376832F12C1E0C3872B4D3B6";
//    private static final String SECRET = "3511dd3079c54976ac4d11845f94c756";
//    private static final String SIID = "5d45f85fc12948ad8603abf3b69c6db4";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private ExpressageUtil() {

    }


    public static ExpressageCompanyResponse queryExpressCompany(String expressNum) {

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(String.format(QUERY_URL, expressNum, KEY)))
                .build();


        HttpResponse<String> response = null;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Express >>> Request the third-party express 100 to check the link abnormality：{}", response.statusCode());
                throw new ServiceException(AdminErrorCode.E16701);
            }
            OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            List<ExpressageCompanyResponse.ExpressCompany> expressCompanies = OBJECT_MAPPER.readValue(response.body(), new TypeReference<>() {
            });
            ExpressageCompanyResponse expressageCompanyResponse = new ExpressageCompanyResponse();
            expressageCompanyResponse.setReturnCode("200");
            expressageCompanyResponse.setMessage("成功");
            expressageCompanyResponse.setResult(Boolean.TRUE);
            expressageCompanyResponse.setTrackNumber(expressNum);
            expressageCompanyResponse.setExpressCompanies(expressCompanies);
            return expressageCompanyResponse;
        } catch (IOException e) {
            if (Objects.isNull(response)) {
                log.error("Express >>> The request is abnormal. HttpResponse<String> response is null");
                throw new ServiceException(AdminErrorCode.E16701);
            }
            ExpressageCompanyResponse expressageCompanyResponse;
            try {
                OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                expressageCompanyResponse = OBJECT_MAPPER.readValue(response.body(), new TypeReference<>() {
                });
                expressageCompanyResponse.setTrackNumber(expressNum);
            } catch (JsonProcessingException ex) {
                log.error("Express >>> The query response data of Express 100 is abnormal, {}", ex.toString());
                throw new ServiceException(AdminErrorCode.E16702);
            }
            return expressageCompanyResponse;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Express >>> The request is abnormal. HttpResponse<String> response is null, {}", e.getMessage());
            ExpressageCompanyResponse expressageCompanyResponse = new ExpressageCompanyResponse();
            expressageCompanyResponse.setReturnCode("201");
            expressageCompanyResponse.setMessage("请求异常");
            expressageCompanyResponse.setResult(Boolean.FALSE);
            expressageCompanyResponse.setTrackNumber(expressNum);
            return expressageCompanyResponse;

        }
    }


    public static QueryTrackResp testQueryTrack(String companyConstant, String expressNum, String phone) {

        QueryTrackReq queryTrackReq = new QueryTrackReq();
        QueryTrackParam queryTrackParam = new QueryTrackParam();
        queryTrackParam.setCom(companyConstant);
        if (CharSequenceUtil.isNotBlank(companyConstant)
                && companyConstant.toLowerCase().contains(CompanyConstant.SF)
                && CharSequenceUtil.isBlank(phone)) {
            throw new ServiceException(AdminErrorCode.E16703);
        }

        queryTrackParam.setNum(expressNum);
        queryTrackParam.setPhone(phone);
        queryTrackParam.setResultv2("4");
        String param = new Gson().toJson(queryTrackParam);

        queryTrackReq.setParam(param);
        queryTrackReq.setCustomer(CUSTOMER);
        queryTrackReq.setSign(SignUtils.querySign(param, KEY, CUSTOMER));

        IBaseClient baseClient = new QueryTrack();
        HttpResult execute;
        try {
            execute = baseClient.execute(queryTrackReq);
            String body = execute.getBody();
            if (execute.getStatus() == 200) {
                // 忽略反参中出现的未知属性，导致反序列化错误
                OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                return OBJECT_MAPPER.readValue(body, new TypeReference<>() {
                });
            }
        } catch (Exception e) {
            throw new ServiceException(AdminErrorCode.E16704);
        }

        return new QueryTrackResp();
    }

    private static final ArrayList<String> COUNTRY_CODE_LIST = new ArrayList<>(Arrays.asList("3", "301", "302", "303", "304"));
    // 定义状态码常量
    private static final String STATUS_CODE_COURIER_INFO = "5";
    private static final String DEBANG_STATUS_CODE_COURIER_INFO = "501";

    /**
     * 获取快递员信息
     * 该方法从查询轨迹响应中提取快递员的相关信息，包括公司代码、出发地、目的地、快递单号、快递公司中文名称、快递员姓名和电话
     *
     * @param queryTrackResp 查询轨迹响应对象，包含快递轨迹信息
     * @return ExpressageCompanyCourierResponse对象，包含提取出的快递员信息
     */
    public static ExpressageCompanyCourierResponse getExpressageCourierInfo(QueryTrackResp queryTrackResp) {
        // 创建快递员响应对象以存储提取的信息
        ExpressageCompanyCourierResponse courierResponse = new ExpressageCompanyCourierResponse();
        // 设置快递公司代码
        courierResponse.setCompanyCode(queryTrackResp.getCom());
        // 获取轨迹信息中的路由信息
        QueryTrackRouteInfo routeInfo = queryTrackResp.getRouteInfo();
        // 如果路由信息不为空，则设置出发地和目的地
        if (ObjectUtil.isNotNull(routeInfo)) {
            courierResponse.setFrom(getCityFromFullName(routeInfo.getFrom()));
            courierResponse.setTo(getCityFromFullName(routeInfo.getTo()));
        }
        // 设置快递单号
        courierResponse.setNu(queryTrackResp.getNu());

        // 根据公司代码获取快递公司枚举对象
        CourierCompanyEnum companyEnum = CourierCompanyEnum.getRegexByCode(queryTrackResp.getCom());

        // 获取轨迹数据并遍历
        List<QueryTrackData> trackDataList = queryTrackResp.getData();
        if (ObjectUtil.isNull(trackDataList)) {
            return courierResponse;
        }

        courierResponse.setTracks(trackDataList);
        // 提前编译正则表达式
        Pattern pattern = getPattern(companyEnum);

        for (QueryTrackData datum : trackDataList) {
            // 设置首次出现的非空状态
            if (ObjectUtil.isNull(courierResponse.getStatus())) {
                courierResponse.setStatus(datum.getStatus());
            }

            String statusCode = datum.getStatusCode();

            if (COUNTRY_CODE_LIST.contains(statusCode) && CharSequenceUtil.isBlank(courierResponse.getSignTime())) {
                courierResponse.setSignTime(datum.getFtime());
            }

            // 单一 continue 条件：如果公司枚举为空 或 状态码不匹配，则跳过本次循环
            if (Objects.isNull(companyEnum)) {
                continue;
            }

            // 设置公司中文名
            courierResponse.setCompanyCnName(companyEnum.getPrefix());

            // 使用预编译的正则进行匹配
            if (pattern != null && STATUS_CODE_COURIER_INFO.equals(statusCode)) {
                matchCourierInfo(datum, pattern, courierResponse);
            }

            if (pattern != null && companyEnum.getCode().equals("debangwuliu") && DEBANG_STATUS_CODE_COURIER_INFO.equals(statusCode)) {
                matchCourierInfo(datum, pattern, courierResponse);
            }
        }

        return courierResponse;
    }

    private static void matchCourierInfo(QueryTrackData datum, Pattern pattern, ExpressageCompanyCourierResponse courierResponse) {
        Matcher matcher = pattern.matcher(datum.getContext());
        if (matcher.find()) {
            // 如果找到了匹配的部分，则提取名字和电话
            String name = matcher.group(1);
            String phone = matcher.group(2);
            courierResponse.setCourierName(name);
            courierResponse.setCourierPhone(phone);
        } else {
            // 匹配失败，记录日志
            log.error("未找到快递员信息匹配项，内容：{}", datum.getContext());
        }
    }

    @Nullable
    private static Pattern getPattern(CourierCompanyEnum companyEnum) {
        Pattern pattern = null;
        if (Objects.nonNull(companyEnum) && CharSequenceUtil.isNotBlank(companyEnum.getRegex())) {
            try {
                pattern = Pattern.compile(companyEnum.getRegex());
            } catch (Exception e) {
                log.error("正则表达式编译失败: {}", companyEnum.getRegex());
            }
        }
        return pattern;
    }

    public static String getCityFromFullName(QueryTrackPosition position) {
        if (ObjectUtil.isNull(position)) {
            return null;
        }
        String fullName = position.getName();
        if (CharSequenceUtil.isBlank(fullName)) {
            return null;
        }
        String[] parts = fullName.split(",");
        if (parts.length >= 2) {
            return parts[1].trim();
        } else {
            return fullName.trim();
        }

    }
}
