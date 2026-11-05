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

    public UserAddressService(UserAddressMapper addressMapper, AppUserMapper userMapper) {
        this.addressMapper = addressMapper;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public List<UserAddress> findAll(Long userId) {
        if (userMapper.findById(userId) == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
        return addressMapper.findByUserId(userId);
    }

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

    @Transactional
    public void setDefault(Long userId, Long id) {
        lockOwner(userId);
        findOwned(userId, id);
        addressMapper.clearDefault(userId);
        addressMapper.setDefault(id, userId);
    }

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

    private UserAddress findOwned(Long userId, Long id) {
        UserAddress address = addressMapper.findOwned(id, userId);
        if (address == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "收货地址不存在");
        }
        return address;
    }

    private void lockOwner(Long userId) {
        // 即使还没有地址，也能锁住同一用户，串行执行该用户的默认地址修改。
        if (userMapper.lockById(userId) == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
    }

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
