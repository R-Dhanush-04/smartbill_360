
import { useEffect, useMemo, useState } from "react";
import purchaseService from "../../services/purchaseService";

function GoodsReceiptForm({ purchase, onSuccess, onCancel }) {
    const [notes, setNotes] = useState("");
    const [receivedQuantities, setReceivedQuantities] = useState({});
    const [receivedItems, setReceivedItems] = useState([]);
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");

    useEffect(() => {
        let active = true;

        const loadReceipts = async () => {
            try {
                const response = await purchaseService.getPurchaseGoodsReceipts(purchase.id);

                if (!active) return;

                const receipts = Array.isArray(response)
                    ? response
                    : Array.isArray(response?.content)
                        ? response.content
                        : Array.isArray(response?.data)
                            ? response.data
                            : [];

                const totals = {};

                receipts.forEach((receipt) => {
                    (Array.isArray(receipt.items) ? receipt.items : [])
                        .forEach((item) => {
                            const itemId = item.purchaseItemId;
                            const quantity = Number(item.receivedQuantity);

                            if (
                                itemId != null &&
                                Number.isFinite(quantity) &&
                                quantity > 0
                            ) {
                                totals[itemId] =
                                    (totals[itemId] || 0) + quantity;
                            }
                        });
                });

                const items = Array.isArray(purchase.items)
                    ? purchase.items
                    : [];

                setReceivedItems(
                    items.map((item) => ({
                        ...item,
                        alreadyReceived: totals[item.id] || 0
                    }))
                );
            } catch (err) {
                if (active) {
                    setError(
                        err.response?.data?.message ||
                        "Unable to load previous goods receipts."
                    );
                }
            } finally {
                if (active) {
                    setLoading(false);
                }
            }
        };

        if (purchase?.id) {
            loadReceipts();
        }

        return () => {
            active = false;
        };
    }, [purchase?.id, purchase?.items]);

    const remainingItems = useMemo(
        () =>
            receivedItems.map((item) => ({
                ...item,
                remaining: Math.max(
                    0,
                    Number(item.quantity) - item.alreadyReceived
                )
            })),
        [receivedItems]
    );

    const updateQuantity = (itemId, value) => {
        setReceivedQuantities((previous) => ({
            ...previous,
            [itemId]: value
        }));
    };

    const handleSubmit = async (event) => {
        event.preventDefault();
        setError("");

        const items = remainingItems
            .filter(
                (item) =>
                    Number(receivedQuantities[item.id] || 0) > 0
            )
            .map((item) => ({
                purchaseItemId: item.id,
                receivedQuantity: Number(receivedQuantities[item.id])
            }));

        if (items.length === 0) {
            setError("Enter at least one received quantity.");
            return;
        }

        for (const item of items) {
            const purchaseItem = remainingItems.find(
                (current) => current.id === item.purchaseItemId
            );

            if (
                !purchaseItem ||
                !Number.isFinite(item.receivedQuantity) ||
                item.receivedQuantity <= 0 ||
                item.receivedQuantity > purchaseItem.remaining
            ) {
                setError(
                    `Invalid received quantity for ${
                        purchaseItem?.productName || "selected product"
                    }. Remaining quantity: ${purchaseItem?.remaining ?? 0}`
                );
                return;
            }
        }

        try {
            setSaving(true);

            await purchaseService.createGoodsReceipt({
                purchaseId: purchase.id,
                notes: notes.trim(),
                items
            });

            await onSuccess?.();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to create goods receipt."
            );
        } finally {
            setSaving(false);
        }
    };

    if (loading) {
        return (
            <div className="purchase-state">
                Loading receipt details...
            </div>
        );
    }

    return (
        <form className="purchase-form" onSubmit={handleSubmit}>
            {error && (
                <div className="purchase-alert" role="alert">
                    {error}
                </div>
            )}

            <div className="purchase-items-heading">
                <div>
                    <h3>Goods Receipt</h3>
                    <p>Purchase: {purchase.purchaseNumber}</p>
                </div>
            </div>

            {remainingItems.map((item) => (
                <div className="purchase-item-card" key={item.id}>
                    <div className="purchase-item-title">
                        <strong>{item.productName}</strong>
                        <span>Ordered: {item.quantity}</span>
                    </div>

                    <div className="purchase-item-grid">
                        <div className="purchase-field">
                            <label>Already Received</label>
                            <input
                                value={item.alreadyReceived}
                                disabled
                            />
                        </div>

                        <div className="purchase-field">
                            <label>Remaining</label>
                            <input
                                value={item.remaining}
                                disabled
                            />
                        </div>

                        <div className="purchase-field">
                            <label>Now Receiving</label>
                            <input
                                type="number"
                                min="0"
                                max={item.remaining}
                                step="0.001"
                                value={receivedQuantities[item.id] ?? ""}
                                disabled={item.remaining <= 0}
                                onChange={(event) =>
                                    updateQuantity(
                                        item.id,
                                        event.target.value
                                    )
                                }
                                placeholder="Enter quantity"
                            />
                        </div>
                    </div>
                </div>
            ))}

            <div className="purchase-field purchase-full-width">
                <label>Receipt Notes</label>
                <textarea
                    rows="3"
                    maxLength="500"
                    value={notes}
                    onChange={(event) => setNotes(event.target.value)}
                    placeholder="Optional receipt notes"
                />
            </div>

            <div className="purchase-form-actions">
                <button
                    type="button"
                    className="purchase-btn"
                    onClick={onCancel}
                    disabled={saving}
                >
                    Cancel
                </button>

                <button
                    type="submit"
                    className="purchase-btn purchase-btn-primary"
                    disabled={
                        saving ||
                        remainingItems.every(
                            (item) => item.remaining <= 0
                        )
                    }
                >
                    {saving ? "Saving..." : "Create Goods Receipt"}
                </button>
            </div>
        </form>
    );
}

export default GoodsReceiptForm;
