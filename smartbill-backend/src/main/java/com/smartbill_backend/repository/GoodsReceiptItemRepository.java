
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.GoodsReceiptItem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GoodsReceiptItemRepository
        extends JpaRepository<GoodsReceiptItem, Long> {

    List<GoodsReceiptItem> findByGoodsReceipt_Id(Long goodsReceiptId);
}
