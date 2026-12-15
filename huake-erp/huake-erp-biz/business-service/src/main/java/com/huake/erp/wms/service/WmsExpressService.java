package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.wms.dao.WmsExpressMapper;
import com.huake.erp.wms.entity.WmsExpress;
import com.huake.erp.wms.vo.search.WmsExpressTransSearchVo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * 快递信息表(WmsExpress)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-30
 */
@Service
public class WmsExpressService extends ServiceImpl<WmsExpressMapper, WmsExpress> {

    /**
     * 通过ID查询单条数据
     *
     * @param transId 主键
     * @return 实例对象
     */
    public List<WmsExpress> queryByTransId(Long transId) {
        LambdaQueryWrapper<WmsExpress> queryWrap = new LambdaQueryWrapper<>();
        queryWrap.eq(WmsExpress::getTransId, transId);
        return baseMapper.selectList(queryWrap);
    }


    /**
     * 删除快递信息
     *
     * @param transId 主键
     */
    public void deleteByTransId(Long transId) {
        LambdaQueryWrapper<WmsExpress> queryWrap = new LambdaQueryWrapper<>();
        queryWrap.eq(WmsExpress::getTransId, transId);
        baseMapper.delete(queryWrap);
    }


    /**
     * 查询所有的承运商
     *
     * @return #{@link DownListVo}
     */
    public Set<DownListVo> getAllCarrier(WmsExpressTransSearchVo transSearchVo) {
        return baseMapper.getAllCarrier(transSearchVo);
    }

}

