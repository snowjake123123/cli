package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.model.system.vo.req.SysContactVo;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户导入时用到的数据
 *
 * @author heyangyang
 * @since 2025-03-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class CrmCustomerBaseImportVo extends CrmCustomerBase implements Serializable {

    @Serial
    private static final long serialVersionUID = -452770937991434529L;

    /**
     * 客户详细信息
     */
    private CrmCustomerDetail detail;

    /**
     * 联系人信息
     */
    private List<SysContactVo> sysContactList;

    /**
     * 分管人信息
     */
    private List<CrmChargeUserVo> crmChargeUserList;

    /**
     * 分管人信息
     */
    private CrmChargeUser oldChargeUser;

    /**
     * 部门信息
     */
    private List<CrmOpenPoolDeptRelationVo> deptList;

    /**
     * 使用序列化实现深拷贝
     *
     * @return {@link CrmCustomerBaseImportVo }
     */
    public CrmCustomerBaseImportVo deepClone() {
        try {
            // 将对象写入字节流
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ObjectOutputStream oos = new ObjectOutputStream(bos);
            oos.writeObject(this);

            // 从字节流中读取对象
            ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
            ObjectInputStream ois = new ObjectInputStream(bis);
            return (CrmCustomerBaseImportVo) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            // 处理序列化异常
            throw new RuntimeException("深拷贝失败", e);
        }
    }
}