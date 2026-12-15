package com.huake.erp.business.service;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.model.ValidModel;
import com.huake.erp.model.base.msg.CommonErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2024-04-24
 */
@Service
@Slf4j
@Validated
public class BizValidService {

    @Resource
    private Validator validator;

    public String validWithAnno(ValidModel validModel, Class<?>... groups) {
        //此方法会对未指定分组的约束（Default分组）和groups中包含的分组的约束都生效
        Set<ConstraintViolation<ValidModel>> validate = validator.validate(validModel, groups);
        if (!validate.isEmpty()) {
            for (ConstraintViolation<ValidModel> validModelConstraintViolation : validate) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR,
                        validModelConstraintViolation.getMessage());
            }
        }
        return StrUtil.EMPTY;
    }
}
