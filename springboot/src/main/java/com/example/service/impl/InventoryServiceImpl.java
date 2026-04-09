package com.example.service.impl;

import cn.hutool.core.date.DateUtil;
import com.example.entity.Account;
import com.example.entity.Assets;
import com.example.entity.Inventory;
import com.example.mapper.AssetsMapper;
import com.example.mapper.InventoryMapper;
import com.example.service.InventoryService;
import com.example.utils.TokenUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 资产盘点业务处理实现
 **/
@Service
public class InventoryServiceImpl implements InventoryService {

    @Resource
    private InventoryMapper inventoryMapper;
    
    @Resource
    private AssetsMapper assetsMapper;

    @Override
    public void add(Inventory inventory) {
        Account currentUser = TokenUtils.getCurrentUser();
        
        // 验证资产是否存在
        if (inventory.getAssetsId() != null) {
            Assets assets = assetsMapper.selectById(inventory.getAssetsId());
            if (assets == null) {
                throw new RuntimeException("资产不存在");
            }
            // 设置资产信息
            inventory.setAssetsName(assets.getName());
            inventory.setAssetsNo(assets.getNo());
        }
        
        // 设置盘点人信息
        inventory.setStaffId(currentUser.getId());
        inventory.setStaffName(currentUser.getName());
        
        // 设置盘点时间
        if (inventory.getInventoryTime() == null) {
            inventory.setInventoryTime(DateUtil.now());
        }
        
        // 设置默认状态
        if (inventory.getStatus() == null) {
            inventory.setStatus("待盘点");
        }
        
        // 设置默认结果
        if (inventory.getResult() == null) {
            inventory.setResult("正常");
        }
        
        inventoryMapper.insert(inventory);
    }

    @Override
    public void deleteById(Integer id) {
        inventoryMapper.deleteById(id);
    }

    @Override
    public void deleteBatch(List<Integer> ids) {
        for (Integer id : ids) {
            inventoryMapper.deleteById(id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 添加事务控制，保证同步过程原子性
    public void updateById(Inventory inventory) {
        // 1. 如果修改了资产ID，同步更新盘点记录中的资产信息
        if (inventory.getAssetsId() != null) {
            Assets assets = assetsMapper.selectById(inventory.getAssetsId());
            if (assets != null) {
                inventory.setAssetsName(assets.getName());
                inventory.setAssetsNo(assets.getNo());
            }
        }

        // 2. 方案 A 核心同步逻辑：判断盘点记录是否被管理员标记为“已确认”
        if ("已确认".equals(inventory.getStatus()) && inventory.getAssetsId() != null) {

            // 【核心修改点】：如果盘点结果“不是正常”（即异常或丢失），才去查固定资产表并更新！
            // 如果是“正常”，则进不去这个 if，完全不会对固定资产表做任何修改。
            if (!"正常".equals(inventory.getResult())) {
                Assets targetAsset = assetsMapper.selectById(inventory.getAssetsId());
                if (targetAsset != null) {
                    boolean needUpdateAsset = false;

                    // 2.1 同步位置：如果盘点位置已填写且与原资产位置不符
                    if (inventory.getLocation() != null && !inventory.getLocation().isEmpty()
                            && !inventory.getLocation().equals(targetAsset.getLocation())) {
                        targetAsset.setLocation(inventory.getLocation());
                        needUpdateAsset = true;
                    }

                    // 2.2 根据盘点结果同步资产状态 (只剩下丢失和异常的情况)
                    if ("丢失".equals(inventory.getResult())) {
                        targetAsset.setStatus("丢失");
                        needUpdateAsset = true;
                    } else if ("异常".equals(inventory.getResult())) {
                        targetAsset.setStatus("异常");
                        needUpdateAsset = true;
                    }

                    // 执行资产表更新
                    if (needUpdateAsset) {
                        assetsMapper.updateById(targetAsset);
                    }
                }
            }
        }

        // 3. 最后更新盘点记录自身 (不管是不是正常，盘点表自身的状态都要更新为“已确认”)
        inventoryMapper.updateById(inventory);
    }

    @Override
    public Inventory selectById(Integer id) {
        return inventoryMapper.selectById(id);
    }

    @Override
    public List<Inventory> selectAll(Inventory inventory) {
        return inventoryMapper.selectAll(inventory);
    }

    @Override
    public PageInfo<Inventory> selectPage(Inventory inventory, Integer pageNum, Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<Inventory> list = inventoryMapper.selectAll(inventory);
        return PageInfo.of(list);
    }

    @Override
    public List<Inventory> getRecentInventory(Integer limit) {
        return inventoryMapper.selectRecent(limit);
    }
} 