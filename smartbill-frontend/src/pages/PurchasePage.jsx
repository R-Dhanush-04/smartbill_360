
import { useCallback, useEffect, useMemo, useState } from "react";
import {
    Search,
    Plus,
    Eye,
    CreditCard,
    PackageCheck,
    RotateCcw,
    RefreshCw,
    X
} from "lucide-react";

import purchaseService from "../services/purchaseService";
import PurchaseForm from "../components/purchases/PurchaseForm";
import GoodsReceiptForm from "../components/purchases/GoodsReceiptForm";
import "../styles/purchases.css";

const today = () => {
    const date = new Date();

    return new Date(
        date.getTime() - date.getTimezoneOffset() * 60000
    ).toISOString().slice(0, 10);
};

const emptyPayment = {
    amount: "",
    paymentDate: today(),
    paymentMethod: "CASH",
    referenceNumber: "",
    notes: ""
};

const formatAmount = (value) =>
    Number(value || 0).toLocaleString("en-IN", {
        style: "currency",
        currency: "INR",
        maximumFractionDigits: 2
    });

const formatDate = (value) => {
    if (!value) return "-";

    const date = new Date(`${value}`.slice(0, 10));

    return Number.isNaN(date.getTime())
        ? "-"
        : date.toLocaleDateString("en-IN");
};

const getRows = (response) => {
    if (Array.isArray(response)) return response;
    if (Array.isArray(response?.content)) return response.content;
    if (Array.isArray(response?.data)) return response.data;

    return [];
};

function Modal({ title, onClose, children, wide = false }) {
    return (
        <div
            className="purchase-modal-backdrop"
            onMouseDown={onClose}
        >
            <div
                className={`purchase-modal ${
                    wide ? "purchase-modal-wide" : ""
                }`}
                onMouseDown={(event) => event.stopPropagation()}
            >
                <div className="purchase-modal-header">
                    <h2>{title}</h2>

                    <button
                        type="button"
                        className="purchase-icon-btn"
                        onClick={onClose}
                        aria-label="Close"
                    >
                        <X size={20} />
                    </button>
                </div>

                <div className="purchase-modal-body">
                    {children}
                </div>
            </div>
        </div>
    );
}

function PurchasePage() {
    const [purchases, setPurchases] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    const [search, setSearch] = useState("");
    const [status, setStatus] = useState("");
    const [fromDate, setFromDate] = useState("");
    const [toDate, setToDate] = useState("");

    const [modal, setModal] = useState("");
    const [selectedPurchase, setSelectedPurchase] = useState(null);
    const [detailsLoading, setDetailsLoading] = useState(false);

    const [payment, setPayment] = useState(emptyPayment);
    const [paymentHistory, setPaymentHistory] = useState([]);
    const [returnHistory, setReturnHistory] = useState([]);
    const [receipts, setReceipts] = useState([]);
    const [paymentSaving, setPaymentSaving] = useState(false);
    const [returnSaving, setReturnSaving] = useState(false);

    const [returnDate, setReturnDate] = useState(today());
    const [returnReason, setReturnReason] = useState("");
    const [returnItems, setReturnItems] = useState({});

    const [outstanding, setOutstanding] = useState(null);
    const [outstandingLoading, setOutstandingLoading] = useState(false);

    const loadPurchases = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const hasFilters = Boolean(
                search.trim() || status || fromDate || toDate
            );

            const response = hasFilters
                ? await purchaseService.filter({
                    search: search.trim() || undefined,
                    status: status || undefined,
                    fromDate: fromDate || undefined,
                    toDate: toDate || undefined,
                    page: 0,
                    size: 100
                })
                : await purchaseService.getAll();

            setPurchases(getRows(response));
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load purchases."
            );
        } finally {
            setLoading(false);
        }
    }, [search, status, fromDate, toDate]);

   useEffect(() => {
    let active = true;

    const fetchPurchases = async () => {
        try {
            setLoading(true);
            setError("");

            const hasFilters = Boolean(
                search.trim() || status || fromDate || toDate
            );

            const response = hasFilters
                ? await purchaseService.filter({
                    search: search.trim() || undefined,
                    status: status || undefined,
                    fromDate: fromDate || undefined,
                    toDate: toDate || undefined,
                    page: 0,
                    size: 100
                })
                : await purchaseService.getAll();

            if (active) {
                setPurchases(getRows(response));
            }
        } catch (err) {
            if (active) {
                setError(
                    err.response?.data?.message ||
                    "Unable to load purchases."
                );
            }
        } finally {
            if (active) {
                setLoading(false);
            }
        }
    };

    fetchPurchases();

    return () => {
        active = false;
    };
}, [search, status, fromDate, toDate]);

    const loadOutstanding = async () => {
        try {
            setOutstandingLoading(true);

            const response =
                await purchaseService.getSupplierOutstanding();

            setOutstanding(response);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load supplier outstanding."
            );
        } finally {
            setOutstandingLoading(false);
        }
    };

    useEffect(() => {
    let active = true;

    const fetchOutstanding = async () => {
        try {
            setOutstandingLoading(true);

            const response =
                await purchaseService.getSupplierOutstanding();

            if (active) {
                setOutstanding(response);
            }
        } catch (err) {
            if (active) {
                setError(
                    err.response?.data?.message ||
                    "Unable to load supplier outstanding."
                );
            }
        } finally {
            if (active) {
                setOutstandingLoading(false);
            }
        }
    };

    fetchOutstanding();

    return () => {
        active = false;
    };
}, []);

    const closeModal = () => {
        setModal("");
        setSelectedPurchase(null);
        setError("");
        setDetailsLoading(false);
    };

    const loadPurchaseHistories = async (purchaseId) => {
        const [payments, returns, goodsReceipts] = await Promise.all([
            purchaseService.getPayments(purchaseId),
            purchaseService.getPurchaseReturns(purchaseId),
            purchaseService.getPurchaseGoodsReceipts(purchaseId)
        ]);

        setPaymentHistory(getRows(payments));
        setReturnHistory(getRows(returns));
        setReceipts(getRows(goodsReceipts));
    };

    const openDetails = async (purchase) => {
        try {
            setError("");
            setDetailsLoading(true);
            setPaymentHistory([]);
            setReturnHistory([]);
            setReceipts([]);
            setSelectedPurchase(null);
            setModal("details");

            const response =
                await purchaseService.getById(purchase.id);

            setSelectedPurchase(response);

            await loadPurchaseHistories(purchase.id);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load purchase details."
            );

            setModal("");
        } finally {
            setDetailsLoading(false);
        }
    };

    const openPayment = async (purchase) => {
        try {
            setError("");
            setPaymentHistory([]);
            setReturnHistory([]);
            setReceipts([]);
            setDetailsLoading(true);
            setSelectedPurchase(purchase);
            setPayment(emptyPayment);
            setModal("payment");

            await loadPurchaseHistories(purchase.id);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load purchase histories."
            );
        } finally {
            setDetailsLoading(false);
        }
    };

    const openReturn = async (purchase) => {
        try {
            setError("");
            setReturnHistory([]);
            setSelectedPurchase(null);

            const [purchaseResponse, returnsResponse] =
                await Promise.all([
                    purchaseService.getById(purchase.id),
                    purchaseService.getPurchaseReturns(purchase.id)
                ]);

            setSelectedPurchase(purchaseResponse);
            setReturnHistory(getRows(returnsResponse));
            setReturnDate(today());
            setReturnReason("");
            setReturnItems({});
            setModal("return");
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load purchase return details."
            );
        }
    };

    const openReceipt = async (purchase) => {
        try {
            setError("");

            const response =
                await purchaseService.getById(purchase.id);

            setSelectedPurchase(response);
            setModal("receipt");
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load purchase details."
            );
        }
    };

    // Calculate previously returned quantity for a purchase item.
    const getReturnedQuantity = (purchaseItemId) => {
        return returnHistory.reduce((total, returnRecord) => {
            if (
                returnRecord.status === "CANCELLED" ||
                returnRecord.status === "REJECTED"
            ) {
                return total;
            }

            const returnedItem = (returnRecord.items || []).find(
                (item) =>
                    Number(item.purchaseItemId) ===
                    Number(purchaseItemId)
            );

            return total + Number(returnedItem?.quantity || 0);
        }, 0);
    };

    // Calculate remaining returnable quantity.
    const getRemainingReturnQuantity = (item) => {
        const alreadyReturned = getReturnedQuantity(item.id);

        return Math.max(
            0,
            Number(item.quantity) - alreadyReturned
        );
    };

    const submitPayment = async (event) => {
        event.preventDefault();

        if (paymentSaving || !selectedPurchase) return;

        setError("");
        setSuccess("");

        const amount = Number(payment.amount);

        if (!Number.isFinite(amount) || amount <= 0) {
            setError("Enter a valid payment amount.");
            return;
        }

        if (
            amount >
            Number(selectedPurchase.outstandingAmount || 0)
        ) {
            setError(
                "Payment amount cannot exceed the outstanding amount."
            );
            return;
        }

        try {
            setPaymentSaving(true);

            await purchaseService.addPayment(
                selectedPurchase.id,
                {
                    amount,
                    paymentDate: payment.paymentDate || null,
                    paymentMethod: payment.paymentMethod,
                    referenceNumber: payment.referenceNumber.trim(),
                    notes: payment.notes.trim()
                }
            );

            setSuccess(
                "Purchase payment recorded successfully."
            );

            setPayment(emptyPayment);

            const updatedPurchase =
                await purchaseService.getById(selectedPurchase.id);

            setSelectedPurchase(updatedPurchase);

            await loadPurchases();
            await loadOutstanding();
            await loadPurchaseHistories(selectedPurchase.id);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to record purchase payment."
            );
        } finally {
            setPaymentSaving(false);
        }
    };

    const submitReturn = async (event) => {
        event.preventDefault();

        if (returnSaving || !selectedPurchase) return;

        setError("");
        setSuccess("");

        const items = (selectedPurchase.items || [])
            .filter(
                (item) =>
                    Number(returnItems[item.id] || 0) > 0
            )
            .map((item) => ({
                purchaseItemId: item.id,
                quantity: Number(returnItems[item.id])
            }));

        if (items.length === 0) {
            setError("Enter at least one return quantity.");
            return;
        }

        for (const item of items) {
            const originalItem = selectedPurchase.items.find(
                (current) =>
                    current.id === item.purchaseItemId
            );

            if (!originalItem) {
                setError("Invalid purchase item selected.");
                return;
            }

            const remainingQuantity =
                getRemainingReturnQuantity(originalItem);

            if (
                !Number.isFinite(item.quantity) ||
                item.quantity <= 0 ||
                item.quantity > remainingQuantity
            ) {
                setError(
                    `Invalid return quantity for ${
                        originalItem.productName
                    }. Remaining returnable quantity: ${
                        remainingQuantity
                    }`
                );
                return;
            }
        }

        try {
            setReturnSaving(true);

            await purchaseService.createReturn({
                purchaseId: selectedPurchase.id,
                returnDate: returnDate || null,
                reason: returnReason.trim(),
                items
            });

            setSuccess(
                "Purchase return submitted successfully."
            );

            closeModal();

            await loadPurchases();
            await loadOutstanding();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to create purchase return."
            );
        } finally {
            setReturnSaving(false);
        }
    };

    const cancelPurchase = async (purchase) => {
        const confirmed = window.confirm(
            `Cancel purchase ${purchase.purchaseNumber}?`
        );

        if (!confirmed) return;

        try {
            setError("");

            await purchaseService.cancel(purchase.id);

            setSuccess("Purchase cancelled successfully.");

            await loadPurchases();
            await loadOutstanding();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to cancel purchase."
            );
        }
    };

    const stats = useMemo(
        () => ({
            count: purchases.length,
            total: purchases.reduce(
                (sum, item) =>
                    sum + Number(item.totalAmount || 0),
                0
            ),
            paid: purchases.reduce(
                (sum, item) =>
                    sum + Number(item.paidAmount || 0),
                0
            ),
            due: purchases.reduce(
                (sum, item) =>
                    sum + Number(item.outstandingAmount || 0),
                0
            )
        }),
        [purchases]
    );

    const renderHistory = (items) => {
        if (!items.length) {
            return (
                <p className="purchase-empty">
                    No records available.
                </p>
            );
        }

        return (
            <div className="purchase-history-list">
                {items.map((item, index) => (
                    <div
                        className="purchase-history-row"
                        key={item.id ?? index}
                    >
                        <div>
                            <strong>
                                {item.paymentMethod ||
                                    item.returnNumber ||
                                    item.receiptNumber ||
                                    item.referenceNumber ||
                                    `Record ${index + 1}`}
                            </strong>

                            <span>
                                {formatDate(
                                    item.paymentDate ||
                                    item.returnDate ||
                                    item.receivedAt ||
                                    item.createdAt
                                )}
                            </span>
                        </div>

                        <strong>
                            {item.amount != null
                                ? formatAmount(item.amount)
                                : item.totalAmount != null
                                    ? formatAmount(item.totalAmount)
                                    : ""}
                        </strong>
                    </div>
                ))}
            </div>
        );
    };

    return (
        <div className="purchase-page">
            <div className="purchase-page-header">
                <div>
                    <span className="purchase-eyebrow">
                        PROCUREMENT
                    </span>

                    <h1>Purchases</h1>

                    <p>
                        Manage purchase orders, receipts, payments
                        and returns.
                    </p>
                </div>

                <button
                    className="purchase-btn purchase-btn-primary"
                    onClick={() => {
                        setError("");
                        setModal("create");
                    }}
                >
                    <Plus size={18} />
                    New Purchase
                </button>
            </div>

            {error && (
                <div className="purchase-alert" role="alert">
                    {error}

                    <button
                        onClick={() => setError("")}
                        aria-label="Dismiss"
                    >
                        <X size={16} />
                    </button>
                </div>
            )}

            {success && (
                <div className="purchase-success" role="status">
                    {success}

                    <button
                        onClick={() => setSuccess("")}
                        aria-label="Dismiss"
                    >
                        <X size={16} />
                    </button>
                </div>
            )}

            <div className="purchase-stats-grid">
                <div className="purchase-stat-card">
                    <span>Total Purchases</span>
                    <strong>{stats.count}</strong>
                </div>

                <div className="purchase-stat-card purchase-stat-lavender">
                    <span>Purchase Value</span>
                    <strong>{formatAmount(stats.total)}</strong>
                </div>

                <div className="purchase-stat-card purchase-stat-mint">
                    <span>Paid Amount</span>
                    <strong>{formatAmount(stats.paid)}</strong>
                </div>

                <div className="purchase-stat-card purchase-stat-peach">
                    <span>Outstanding</span>
                    <strong>{formatAmount(stats.due)}</strong>
                </div>
            </div>

            <div className="purchase-outstanding-card">
                <div>
                    <span>Supplier Outstanding</span>

                    <strong>
                        {outstandingLoading
                            ? "Loading..."
                            : typeof outstanding === "number" ||
                                typeof outstanding === "string"
                                ? formatAmount(outstanding)
                                : outstanding?.outstandingAmount != null
                                    ? formatAmount(
                                        outstanding.outstandingAmount
                                    )
                                    : outstanding?.totalOutstanding != null
                                        ? formatAmount(
                                            outstanding.totalOutstanding
                                        )
                                        : outstanding
                                            ? "See details"
                                            : "-"}
                    </strong>
                </div>

                <button
                    className="purchase-btn"
                    onClick={loadOutstanding}
                    disabled={outstandingLoading}
                >
                    <RefreshCw size={16} />
                    Refresh
                </button>
            </div>

            <div className="purchase-filter-card">
                <div className="purchase-search">
                    <Search size={18} />

                    <input
                        value={search}
                        onChange={(event) =>
                            setSearch(event.target.value)
                        }
                        placeholder="Search purchase number or supplier..."
                    />
                </div>

                <select
                    value={status}
                    onChange={(event) =>
                        setStatus(event.target.value)
                    }
                >
                    <option value="">All statuses</option>
                    <option value="DRAFT">Draft</option>
                    <option value="PENDING">Pending</option>
                    <option value="PARTIALLY_RECEIVED">
                        Partially Received
                    </option>
                    <option value="RECEIVED">Received</option>
                    <option value="COMPLETED">Completed</option>
                    <option value="CANCELLED">Cancelled</option>
                </select>

                <input
                    type="date"
                    value={fromDate}
                    onChange={(event) =>
                        setFromDate(event.target.value)
                    }
                    aria-label="From date"
                />

                <input
                    type="date"
                    value={toDate}
                    min={fromDate || undefined}
                    onChange={(event) =>
                        setToDate(event.target.value)
                    }
                    aria-label="To date"
                />

                <button
                    className="purchase-btn"
                    onClick={loadPurchases}
                    disabled={loading}
                >
                    <Search size={16} />
                    Filter
                </button>

                <button
                    className="purchase-icon-btn"
                    onClick={() => {
                        setSearch("");
                        setStatus("");
                        setFromDate("");
                        setToDate("");
                    }}
                    title="Clear filters"
                >
                    <RotateCcw size={17} />
                </button>
            </div>

            <div className="purchase-table-card">
                <div className="purchase-table-heading">
                    <h2>Purchase Orders</h2>

                    <button
                        className="purchase-icon-btn"
                        onClick={loadPurchases}
                        title="Refresh"
                    >
                        <RefreshCw size={17} />
                    </button>
                </div>

                {loading ? (
                    <div className="purchase-state">
                        Loading purchases...
                    </div>
                ) : purchases.length === 0 ? (
                    <div className="purchase-empty">
                        No purchases found.
                    </div>
                ) : (
                    <div className="purchase-table-scroll">
                        <table className="purchase-table">
                            <thead>
                                <tr>
                                    <th>Purchase No.</th>
                                    <th>Supplier</th>
                                    <th>Purchase Date</th>
                                    <th>Total</th>
                                    <th>Paid</th>
                                    <th>Outstanding</th>
                                    <th>Status</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>

                            <tbody>
                                {purchases.map((purchase) => (
                                    <tr key={purchase.id}>
                                        <td>
                                            <strong>
                                                {purchase.purchaseNumber}
                                            </strong>
                                        </td>

                                        <td>
                                            {purchase.supplierName || "-"}
                                        </td>

                                        <td>
                                            {formatDate(
                                                purchase.purchaseDate
                                            )}
                                        </td>

                                        <td>
                                            {formatAmount(
                                                purchase.totalAmount
                                            )}
                                        </td>

                                        <td>
                                            {formatAmount(
                                                purchase.paidAmount
                                            )}
                                        </td>

                                        <td>
                                            {formatAmount(
                                                purchase.outstandingAmount
                                            )}
                                        </td>

                                        <td>
                                            <span className="purchase-status">
                                                {purchase.status || "-"}
                                            </span>
                                        </td>

                                        <td>
                                            <div className="purchase-actions">
                                                <button
                                                    className="purchase-icon-btn"
                                                    title="View details"
                                                    onClick={() =>
                                                        openDetails(purchase)
                                                    }
                                                >
                                                    <Eye size={17} />
                                                </button>

                                                <button
                                                    className="purchase-icon-btn"
                                                    title="Record payment"
                                                    onClick={() =>
                                                        openPayment(purchase)
                                                    }
                                                >
                                                    <CreditCard size={17} />
                                                </button>

                                                <button
                                                    className="purchase-icon-btn"
                                                    title="Receive goods"
                                                    onClick={() =>
                                                        openReceipt(purchase)
                                                    }
                                                >
                                                    <PackageCheck size={17} />
                                                </button>

                                                <button
                                                    className="purchase-icon-btn"
                                                    title="Purchase return"
                                                    onClick={() =>
                                                        openReturn(purchase)
                                                    }
                                                >
                                                    <RotateCcw size={17} />
                                                </button>

                                                {purchase.status !== "CANCELLED" &&
                                                    purchase.status !== "COMPLETED" && (
                                                        <button
                                                            className="purchase-icon-btn purchase-icon-danger"
                                                            title="Cancel purchase"
                                                            onClick={() =>
                                                                cancelPurchase(purchase)
                                                            }
                                                        >
                                                            <X size={17} />
                                                        </button>
                                                    )}
                                            </div>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>

            {modal === "create" && (
                <Modal
                    title="Create Purchase"
                    onClose={closeModal}
                    wide
                >
                    <PurchaseForm
                        onCancel={closeModal}
                        onSuccess={async () => {
                            closeModal();
                            setSuccess(
                                "Purchase created successfully."
                            );

                            await loadPurchases();
                            await loadOutstanding();
                        }}
                    />
                </Modal>
            )}

            {modal === "receipt" && selectedPurchase && (
                <Modal
                    title="Receive Goods"
                    onClose={closeModal}
                    wide
                >
                    <GoodsReceiptForm
                        purchase={selectedPurchase}
                        onCancel={closeModal}
                        onSuccess={async () => {
                            closeModal();

                            setSuccess(
                                "Goods receipt created successfully."
                            );

                            await loadPurchases();
                            await loadOutstanding();
                        }}
                    />
                </Modal>
            )}

            {modal === "payment" && selectedPurchase && (
                <Modal
                    title="Purchase Payment"
                    onClose={closeModal}
                    wide
                >
                    <div className="purchase-context">
                        <span>
                            {selectedPurchase.purchaseNumber}
                        </span>

                        <strong>
                            Outstanding:{" "}
                            {formatAmount(
                                selectedPurchase.outstandingAmount
                            )}
                        </strong>
                    </div>

                    <form
                        className="purchase-form"
                        onSubmit={submitPayment}
                    >
                        <div className="purchase-form-grid">
                            <div className="purchase-field">
                                <label>Amount *</label>

                                <input
                                    type="number"
                                    min="0.01"
                                    step="0.01"
                                    required
                                    value={payment.amount}
                                    onChange={(event) =>
                                        setPayment({
                                            ...payment,
                                            amount: event.target.value
                                        })
                                    }
                                />
                            </div>

                            <div className="purchase-field">
                                <label>Payment Date</label>

                                <input
                                    type="date"
                                    value={payment.paymentDate}
                                    onChange={(event) =>
                                        setPayment({
                                            ...payment,
                                            paymentDate: event.target.value
                                        })
                                    }
                                />
                            </div>

                            <div className="purchase-field">
                                <label>Payment Method *</label>

                                <select
                                    required
                                    value={payment.paymentMethod}
                                    onChange={(event) =>
                                        setPayment({
                                            ...payment,
                                            paymentMethod: event.target.value
                                        })
                                    }
                                >
                                    <option value="CASH">Cash</option>
                                    <option value="UPI">UPI</option>
                                    <option value="BANK_TRANSFER">
                                        Bank Transfer
                                    </option>
                                    <option value="CARD">Card</option>
                                    <option value="CHEQUE">Cheque</option>
                                </select>
                            </div>

                            <div className="purchase-field">
                                <label>Reference Number</label>

                                <input
                                    maxLength="100"
                                    value={payment.referenceNumber}
                                    onChange={(event) =>
                                        setPayment({
                                            ...payment,
                                            referenceNumber: event.target.value
                                        })
                                    }
                                />
                            </div>

                            <div className="purchase-field purchase-full-width">
                                <label>Notes</label>

                                <textarea
                                    rows="2"
                                    maxLength="500"
                                    value={payment.notes}
                                    onChange={(event) =>
                                        setPayment({
                                            ...payment,
                                            notes: event.target.value
                                        })
                                    }
                                />
                            </div>
                        </div>

                        <div className="purchase-form-actions">
                            <button
                                type="button"
                                className="purchase-btn"
                                onClick={closeModal}
                                disabled={paymentSaving}
                            >
                                Cancel
                            </button>

                            <button
                                type="submit"
                                className="purchase-btn purchase-btn-primary"
                                disabled={paymentSaving}
                            >
                                {paymentSaving
                                    ? "Recording..."
                                    : "Record Payment"}
                            </button>
                        </div>
                    </form>

                    <h3 className="purchase-subheading">
                        Payment History
                    </h3>

                    {detailsLoading
                        ? (
                            <div className="purchase-state">
                                Loading history...
                            </div>
                        )
                        : renderHistory(paymentHistory)}
                </Modal>
            )}

            {modal === "return" && selectedPurchase && (
                <Modal
                    title="Purchase Return"
                    onClose={closeModal}
                    wide
                >
                    <div className="purchase-context">
                        <span>
                            {selectedPurchase.purchaseNumber}
                        </span>

                        <strong>
                            Select the purchase items and return quantities.
                        </strong>
                    </div>

                    <form
                        className="purchase-form"
                        onSubmit={submitReturn}
                    >
                        <div className="purchase-form-grid">
                            <div className="purchase-field">
                                <label>Return Date</label>

                                <input
                                    type="date"
                                    max={today()}
                                    value={returnDate}
                                    onChange={(event) =>
                                        setReturnDate(event.target.value)
                                    }
                                />
                            </div>

                            <div className="purchase-field">
                                <label>Reason</label>

                                <input
                                    maxLength="500"
                                    value={returnReason}
                                    onChange={(event) =>
                                        setReturnReason(event.target.value)
                                    }
                                    placeholder="Optional reason"
                                />
                            </div>
                        </div>

                        {(selectedPurchase.items || []).map((item) => {
                            const remainingQuantity =
                                getRemainingReturnQuantity(item);

                            return (
                                <div
                                    className="purchase-item-card"
                                    key={item.id}
                                >
                                    <div className="purchase-item-title">
                                        <strong>
                                            {item.productName}
                                        </strong>

                                        <span>
                                            Purchased: {item.quantity}
                                        </span>
                                    </div>

                                    <div className="purchase-item-grid">
                                        <div className="purchase-field">
                                            <label>
                                                Already Returned
                                            </label>

                                            <input
                                                value={
                                                    getReturnedQuantity(item.id)
                                                }
                                                disabled
                                            />
                                        </div>

                                        <div className="purchase-field">
                                            <label>
                                                Remaining Returnable
                                            </label>

                                            <input
                                                value={remainingQuantity}
                                                disabled
                                            />
                                        </div>

                                        <div className="purchase-field">
                                            <label>
                                                Return Quantity
                                            </label>

                                            <input
                                                type="number"
                                                min="0"
                                                max={remainingQuantity}
                                                step="0.001"
                                                value={
                                                    returnItems[item.id] ?? ""
                                                }
                                                disabled={
                                                    remainingQuantity <= 0 ||
                                                    returnSaving
                                                }
                                                onChange={(event) =>
                                                    setReturnItems({
                                                        ...returnItems,
                                                        [item.id]: event.target.value
                                                    })
                                                }
                                                placeholder="Enter quantity"
                                            />
                                        </div>
                                    </div>
                                </div>
                            );
                        })}

                        <div className="purchase-form-actions">
                            <button
                                type="button"
                                className="purchase-btn"
                                onClick={closeModal}
                                disabled={returnSaving}
                            >
                                Cancel
                            </button>

                            <button
                                type="submit"
                                className="purchase-btn purchase-btn-primary"
                                disabled={
                                    returnSaving ||
                                    (selectedPurchase.items || []).every(
                                        (item) =>
                                            getRemainingReturnQuantity(item) <= 0
                                    )
                                }
                            >
                                {returnSaving
                                    ? "Submitting..."
                                    : "Submit Return"}
                            </button>
                        </div>
                    </form>

                    <h3 className="purchase-subheading">
                        Previous Returns
                    </h3>

                    {renderHistory(returnHistory)}
                </Modal>
            )}

            {modal === "details" && (
                <Modal
                    title="Purchase Details"
                    onClose={closeModal}
                    wide
                >
                    {detailsLoading || !selectedPurchase ? (
                        <div className="purchase-state">
                            Loading purchase details...
                        </div>
                    ) : (
                        <>
                            <div className="purchase-detail-grid">
                                <div>
                                    <span>Purchase Number</span>
                                    <strong>
                                        {selectedPurchase.purchaseNumber}
                                    </strong>
                                </div>

                                <div>
                                    <span>Supplier</span>
                                    <strong>
                                        {selectedPurchase.supplierName}
                                    </strong>
                                </div>

                                <div>
                                    <span>Branch</span>
                                    <strong>
                                        {selectedPurchase.branchName}
                                    </strong>
                                </div>

                                <div>
                                    <span>Purchase Date</span>
                                    <strong>
                                        {formatDate(
                                            selectedPurchase.purchaseDate
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Due Date</span>
                                    <strong>
                                        {formatDate(
                                            selectedPurchase.dueDate
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Status</span>
                                    <strong>
                                        {selectedPurchase.status}
                                    </strong>
                                </div>
                            </div>

                            <h3 className="purchase-subheading">
                                Items
                            </h3>

                            <div className="purchase-table-scroll">
                                <table className="purchase-table">
                                    <thead>
                                        <tr>
                                            <th>Product</th>
                                            <th>Quantity</th>
                                            <th>Unit Cost</th>
                                            <th>Tax %</th>
                                            <th>Discount</th>
                                            <th>Total</th>
                                        </tr>
                                    </thead>

                                    <tbody>
                                        {(selectedPurchase.items || []).map(
                                            (item) => (
                                                <tr key={item.id}>
                                                    <td>
                                                        {item.productName}
                                                    </td>
                                                    <td>{item.quantity}</td>
                                                    <td>
                                                        {formatAmount(item.unitCost)}
                                                    </td>
                                                    <td>
                                                        {item.taxPercentage}%
                                                    </td>
                                                    <td>
                                                        {formatAmount(
                                                            item.discountAmount
                                                        )}
                                                    </td>
                                                    <td>
                                                        {formatAmount(
                                                            item.totalAmount
                                                        )}
                                                    </td>
                                                </tr>
                                            )
                                        )}
                                    </tbody>
                                </table>
                            </div>

                            <div className="purchase-totals">
                                <div>
                                    <span>Subtotal</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.subtotal
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Tax</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.taxAmount
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Discount</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.discountAmount
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Total</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.totalAmount
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Paid</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.paidAmount
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Outstanding</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.outstandingAmount
                                        )}
                                    </strong>
                                </div>

                                <div>
                                    <span>Returned</span>
                                    <strong>
                                        {formatAmount(
                                            selectedPurchase.returnedAmount
                                        )}
                                    </strong>
                                </div>
                            </div>

                            {selectedPurchase.notes && (
                                <p className="purchase-notes">
                                    Notes: {selectedPurchase.notes}
                                </p>
                            )}

                            <h3 className="purchase-subheading">
                                Goods Receipts
                            </h3>

                            {renderHistory(receipts)}

                            <h3 className="purchase-subheading">
                                Payments
                            </h3>

                            {renderHistory(paymentHistory)}

                            <h3 className="purchase-subheading">
                                Returns
                            </h3>

                            {renderHistory(returnHistory)}
                        </>
                    )}
                </Modal>
            )}
        </div>
    );
}

export default PurchasePage;
