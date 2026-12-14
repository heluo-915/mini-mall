package com.example.minimall.service;

import com.example.minimall.dto.AddressSaveRequest;
import com.example.minimall.entity.UserAddress;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.mapper.AppUserMapper;
import com.example.minimall.mapper.UserAddressMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserAddressService {
    private final UserAddressMapper addressMapper;
    private final AppUserMapper userMapper;

    // 通过构造方法初始化UserAddressService，并注入所需依赖
    public UserAddressService(UserAddressMapper addressMapper, AppUserMapper userMapper) {
        this.addressMapper = addressMapper;
        this.userMapper = userMapper;
    }

    // 确认用户存在后查询其全部收货地址
    @Transactional(readOnly = true)
    public List<UserAddress> findAll(Long userId) {
        if (userMapper.findById(userId) == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
        return addressMapper.findByUserId(userId);
    }

    // 新增地址，并按请求或首条地址规则设置默认地址
    @Transactional
    public Long create(Long userId, AddressSaveRequest request) {
        lockOwner(userId);
        UserAddress address = fromRequest(userId, request);
        boolean makeDefault = Boolean.TRUE.equals(request.getIsDefault())
                || addressMapper.countByUserId(userId) == 0;
        address.setIsDefault(makeDefault);
        if (makeDefault) {
            addressMapper.clearDefault(userId);
        }
        addressMapper.insert(address);
        return address.getId();
    }

    // 检查地址归属后修改地址，必要时调整默认地址
    @Transactional
    public void update(Long userId, Long id, AddressSaveRequest request) {
        lockOwner(userId);
        findOwned(userId, id);
        UserAddress address = fromRequest(userId, request);
        address.setId(id);
        if (Boolean.TRUE.equals(address.getIsDefault())) {
            addressMapper.clearDefault(userId);
        }
        addressMapper.update(address);
    }

    // 锁定用户并将其指定地址设为唯一默认地址
    @Transactional
    public void setDefault(Long userId, Long id) {
        lockOwner(userId);
        findOwned(userId, id);
        addressMapper.clearDefault(userId);
        addressMapper.setDefault(id, userId);
    }

    // 删除本人地址；删除默认地址时选择剩余地址作为默认
    @Transactional
    public void delete(Long userId, Long id) {
        lockOwner(userId);
        UserAddress address = findOwned(userId, id);
        addressMapper.deleteOwned(id, userId);
        if (Boolean.TRUE.equals(address.getIsDefault())) {
            Long replacementId = addressMapper.findFirstId(userId);
            if (replacementId != null) {
                addressMapper.setDefault(replacementId, userId);
            }
        }
    }

    // 查询属于指定用户的地址，不存在时抛出异常
    private UserAddress findOwned(Long userId, Long id) {
        UserAddress address = addressMapper.findOwned(id, userId);
        if (address == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "收货地址不存在");
        }
        return address;
    }

    // 锁定用户记录，串行处理同一用户的默认地址变更
    private void lockOwner(Long userId) {
        // 即使还没有地址，也能锁住同一用户，串行执行该用户的默认地址修改。
        if (userMapper.lockById(userId) == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
    }

    // 将地址请求转换为实体，并清理文本两端空白
    private UserAddress fromRequest(Long userId, AddressSaveRequest request) {
        UserAddress address = new UserAddress();
        address.setUserId(userId);
        address.setReceiverName(request.getReceiverName().trim());
        address.setReceiverPhone(request.getReceiverPhone());
        address.setProvince(request.getProvince().trim());
        address.setCity(request.getCity().trim());
        address.setDistrict(request.getDistrict().trim());
        address.setDetailAddress(request.getDetailAddress().trim());
        address.setIsDefault(request.getIsDefault());
        return address;
    }
}
