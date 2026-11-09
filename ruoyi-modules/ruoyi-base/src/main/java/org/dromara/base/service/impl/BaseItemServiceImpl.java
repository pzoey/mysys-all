package org.dromara.base.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.base.domain.BaseFeatureGroup;
import org.dromara.base.domain.BaseItem;
import org.dromara.base.domain.BaseItemImage;
import org.dromara.base.domain.bo.BaseItemBo;
import org.dromara.base.domain.bo.BaseItemImageBo;
import org.dromara.base.domain.vo.BaseItemImageVo;
import org.dromara.base.domain.vo.BaseItemVo;
import org.dromara.base.mapper.BaseFeatureGroupMapper;
import org.dromara.base.mapper.BaseItemImageMapper;
import org.dromara.base.mapper.BaseItemMapper;
import org.dromara.base.service.IBaseItemService;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class BaseItemServiceImpl implements IBaseItemService {

    private final BaseItemMapper itemMapper;
    private final BaseItemImageMapper imageMapper;
    private final BaseFeatureGroupMapper featureGroupMapper;

    @Override
    public BaseItemVo queryById(Long itemId) {
        BaseItemVo vo = itemMapper.selectVoById(itemId);
        if (vo == null) {
            return null;
        }
        fillGroupName(List.of(vo));
        vo.setImages(listImages(itemId));
        return vo;
    }

    @Override
    public PageResult<BaseItemVo> queryPageList(BaseItemBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<BaseItem> lqw = buildQueryWrapper(bo);
        Page<BaseItemVo> result = itemMapper.selectVoPage(pageQuery.build(), lqw);
        fillGroupName(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<BaseItemVo> queryList(BaseItemBo bo) {
        List<BaseItemVo> list = itemMapper.selectVoList(buildQueryWrapper(bo));
        fillGroupName(list);
        return list;
    }

    private void fillGroupName(List<BaseItemVo> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> groupIds = list.stream().map(BaseItemVo::getFeatureGroupId).filter(Objects::nonNull).distinct().toList();
        if (groupIds.isEmpty()) {
            return;
        }
        List<BaseFeatureGroup> groups = featureGroupMapper.selectByIds(groupIds);
        Map<Long, String> nameMap = new HashMap<>();
        for (BaseFeatureGroup g : groups) {
            nameMap.put(g.getGroupId(), g.getGroupName());
        }
        for (BaseItemVo vo : list) {
            if (vo.getFeatureGroupId() != null) {
                vo.setFeatureGroupName(nameMap.get(vo.getFeatureGroupId()));
            }
        }
    }

    private LambdaQueryWrapper<BaseItem> buildQueryWrapper(BaseItemBo bo) {
        LambdaQueryWrapper<BaseItem> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getItemCode()), BaseItem::getItemCode, bo.getItemCode());
        lqw.like(StringUtils.isNotBlank(bo.getItemName()), BaseItem::getItemName, bo.getItemName());
        lqw.eq(bo.getFeatureGroupId() != null, BaseItem::getFeatureGroupId, bo.getFeatureGroupId());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), BaseItem::getStatus, bo.getStatus());
        lqw.orderByDesc(BaseItem::getItemId);
        return lqw;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(BaseItemBo bo) {
        BaseItem add = MapstructUtils.convert(bo, BaseItem.class);
        validUnique(add, true);
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        boolean flag = itemMapper.insert(add) > 0;
        if (flag) {
            bo.setItemId(add.getItemId());
            replaceImages(add.getItemId(), bo.getImageOssIds(), add.getCoverOssId());
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(BaseItemBo bo) {
        BaseItem update = MapstructUtils.convert(bo, BaseItem.class);
        validUnique(update, false);
        boolean flag = itemMapper.updateById(update) > 0;
        if (flag && bo.getImageOssIds() != null) {
            replaceImages(update.getItemId(), bo.getImageOssIds(), update.getCoverOssId());
        }
        return flag;
    }

    private void validUnique(BaseItem entity, boolean insert) {
        Long count = itemMapper.selectCount(Wrappers.<BaseItem>lambdaQuery()
            .eq(BaseItem::getItemCode, entity.getItemCode())
            .ne(!insert && entity.getItemId() != null, BaseItem::getItemId, entity.getItemId()));
        if (count != null && count > 0) {
            throw new ServiceException("品号编码已存在：" + entity.getItemCode());
        }
    }

    private void replaceImages(Long itemId, List<Long> ossIds, Long coverOssId) {
        if (ossIds == null) {
            return;
        }
        imageMapper.delete(Wrappers.<BaseItemImage>lambdaQuery().eq(BaseItemImage::getItemId, itemId));
        int sort = 0;
        Long firstOss = null;
        for (Long ossId : ossIds) {
            if (ossId == null) {
                continue;
            }
            if (firstOss == null) {
                firstOss = ossId;
            }
            BaseItemImage image = new BaseItemImage();
            image.setItemId(itemId);
            image.setOssId(ossId);
            image.setSortNum(sort++);
            boolean isCover = coverOssId != null ? coverOssId.equals(ossId) : Objects.equals(firstOss, ossId);
            image.setIsCover(isCover ? "Y" : "N");
            imageMapper.insert(image);
        }
        Long effectiveCover = coverOssId != null ? coverOssId : firstOss;
        if (effectiveCover != null) {
            BaseItem patch = new BaseItem();
            patch.setItemId(itemId);
            patch.setCoverOssId(effectiveCover);
            itemMapper.updateById(patch);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        imageMapper.delete(Wrappers.<BaseItemImage>lambdaQuery().in(BaseItemImage::getItemId, ids));
        return itemMapper.deleteByIds(ids) > 0;
    }

    @Override
    public List<BaseItemImageVo> listImages(Long itemId) {
        return imageMapper.selectVoList(Wrappers.<BaseItemImage>lambdaQuery()
            .eq(BaseItemImage::getItemId, itemId)
            .orderByAsc(BaseItemImage::getSortNum)
            .orderByAsc(BaseItemImage::getImageId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean addImage(BaseItemImageBo bo) {
        BaseItem item = itemMapper.selectById(bo.getItemId());
        if (item == null) {
            throw new ServiceException("品号不存在");
        }
        BaseItemImage image = MapstructUtils.convert(bo, BaseItemImage.class);
        if (image.getSortNum() == null) {
            image.setSortNum(0);
        }
        if (StringUtils.isBlank(image.getIsCover())) {
            image.setIsCover("N");
        }
        boolean flag = imageMapper.insert(image) > 0;
        if (flag && "Y".equalsIgnoreCase(image.getIsCover())) {
            BaseItem patch = new BaseItem();
            patch.setItemId(item.getItemId());
            patch.setCoverOssId(image.getOssId());
            itemMapper.updateById(patch);
            imageMapper.update(null, Wrappers.<BaseItemImage>lambdaUpdate()
                .set(BaseItemImage::getIsCover, "N")
                .eq(BaseItemImage::getItemId, item.getItemId())
                .ne(BaseItemImage::getImageId, image.getImageId()));
            image.setIsCover("Y");
            imageMapper.updateById(image);
        } else if (flag && item.getCoverOssId() == null) {
            BaseItem patch = new BaseItem();
            patch.setItemId(item.getItemId());
            patch.setCoverOssId(image.getOssId());
            itemMapper.updateById(patch);
        }
        return flag;
    }

    @Override
    public Boolean removeImages(Collection<Long> imageIds) {
        return imageMapper.deleteByIds(imageIds) > 0;
    }
}
