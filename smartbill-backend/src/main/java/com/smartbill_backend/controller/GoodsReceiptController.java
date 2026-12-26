
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.GoodsReceiptRequest;
import com.smartbill_backend.dto.GoodsReceiptResponse;
import com.smartbill_backend.service.GoodsReceiptService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goods-receipts")
public class GoodsReceiptController {

    private final GoodsReceiptService goodsReceiptService;

    public GoodsReceiptController(
            GoodsReceiptService goodsReceiptService
    ) {
        this.goodsReceiptService = goodsReceiptService;
    }

    // CREATE PARTIAL OR FULL GRN

    @PostMapping
    public ResponseEntity<GoodsReceiptResponse> receiveGoods(
            @RequestBody GoodsReceiptRequest request
    ) {

        GoodsReceiptResponse response =
                goodsReceiptService.receiveGoods(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // GET ALL GRNs

    @GetMapping
    public ResponseEntity<List<GoodsReceiptResponse>> getAllReceipts() {

        return ResponseEntity.ok(
                goodsReceiptService.getAllReceipts()
        );
    }

    // GET GRNs BY PURCHASE

    @GetMapping("/purchase/{purchaseId}")
    public ResponseEntity<List<GoodsReceiptResponse>> getReceiptsByPurchase(
            @PathVariable Long purchaseId
    ) {

        return ResponseEntity.ok(
                goodsReceiptService.getReceiptsByPurchase(purchaseId)
        );
    }

    // GET GRN BY ID

    @GetMapping("/{receiptId}")
    public ResponseEntity<GoodsReceiptResponse> getReceipt(
            @PathVariable Long receiptId
    ) {

        return ResponseEntity.ok(
                goodsReceiptService.getReceipt(receiptId)
        );
    }
}
