package com.huake.erp.system;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpStatus;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyCourierResponse;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyResponse;
import com.huake.erp.system.util.ExpressageUtil;
import com.kuaidi100.sdk.response.QueryTrackResp;

public class ExpressageTest {


    public static void main(String[] args) throws Exception {
        ExpressageCompanyResponse expressageCompanyResponse = ExpressageUtil.queryExpressCompany("70512643342");
        if (StrUtil.toString(HttpStatus.HTTP_OK).equals(expressageCompanyResponse.getReturnCode())) {
            if (CollUtil.isNotEmpty(expressageCompanyResponse.getExpressCompanies())) {
                for (ExpressageCompanyResponse.ExpressCompany expressCompany : expressageCompanyResponse.getExpressCompanies()) {
                    QueryTrackResp queryTrackResp = ExpressageUtil.testQueryTrack(expressCompany.getComCode(), "70512643342", "");
                    if (ObjectUtil.isNotNull(queryTrackResp) && CollUtil.isNotEmpty(queryTrackResp.getData())) {
                        ExpressageCompanyCourierResponse expressageCourierInfo = ExpressageUtil.getExpressageCourierInfo(queryTrackResp);
                        System.out.println(expressageCourierInfo);
                        System.out.println(queryTrackResp.getData());
                        break;
                    }
                }
            } else {
                System.out.println("未查询到当前 快递单号相关信息");
            }
        } else {
            System.out.println("获取异常：" + expressageCompanyResponse.getMessage());
        }

    }


}
