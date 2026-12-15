package com.huake.erp.edm.client.douyin;

import cn.hutool.json.JSONObject;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 抖音来客线索查询结果
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Getter
@Setter
@ToString
public class DouyinLaikeClueQueryResult {

    private Boolean success = false;

    private Boolean tokenInvalid = false;

    private Boolean retryable = false;

    private String errorMessage;

    private String logId;

    private Integer pageNumber = 1;

    private Integer pageTotal = 0;

    private Integer total = 0;

    private List<JSONObject> clueData = new ArrayList<>();

    private Map<String, String> decryptResultMap = new HashMap<>();
}
