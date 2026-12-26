
import { useEffect, useState } from "react";
import { Plus, Trash2 } from "lucide-react";

import api from "../../api/axios";
import purchaseService from "../../services/purchaseService";

    const today = () => {
    const date = new Date();
    return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
};

const emptyItem = () => ({
    productId: "",
    quantity: "1",
    unitCost: "",
    taxPercentage: "0",
    discountAmount: "0"
});

const getRows = (response) => {
    if (Array.isArray(response)) return response;
    if (Array.isArray(response?.content)) return response.content;
    if (Array.isArray(response?.data)) return response.data;
    return [];
};

const formatAmount = (value) => Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
});

function PurchaseForm({ onSuccess, onCancel }) {
    const [suppliers, setSuppliers] = useState([]);
    const [branches, setBranches] = useState([]);
    const [products, setProducts] = useState([]);

    const [form, setForm] = useState({
        supplierId: "",
        branchId: "",
        supplierInvoiceNumber: "",
        purchaseDate: today(),
        dueDate: "",
        notes: "",
        items: [emptyItem()]
    });

    const [loadingData, setLoadingData] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadOptions = async () => {
            try {
                setLoadingData(true);
                setError("");

                const [supplierResponse, branchResponse, productResponse] = await Promise.all([
                    api.get("/api/suppliers"),
                    api.get("/api/branches"),
                    api.get("/api/products")
                ]);

                setSuppliers(getRows(supplierResponse.data).filter((item) => item.active !== false));
                setBranches(getRows(branchResponse.data).filter((item) => item.active !== false));
                setProducts(getRows(productResponse.data).filter((item) => item.active !== false));
            } catch (err) {
                setError(err.response?.data?.message || "Unable to load suppliers, branches or products.");
            } finally {
                setLoadingData(false);
            }
        };

        loadOptions();
    }, []);

    const updateField = (event) => {
        const { name, value } = event.target;
        setForm((previous) => ({ ...previous, [name]: value }));
    };

    const updateItem = (index, field, value) => {
        setForm((previous) => ({
            ...previous,
            items: previous.items.map((item, itemIndex) =>
                itemIndex === index ? { ...item, [field]: value } : item
            )
        }));
    };

    const addItem = () => {
        setForm((previous) => ({
            ...previous,
            items: [...previous.items, emptyItem()]
        }));
    };

    const removeItem = (index) => {
        setForm((previous) => ({
            ...previous,
            items: previous.items.filter((_, itemIndex) => itemIndex !== index)
        }));
    };

    const calculateItemTotal = (item) => {
        const quantity = Number(item.quantity) || 0;
        const unitCost = Number(item.unitCost) || 0;
        const tax = Number(item.taxPercentage) || 0;
        const discount = Number(item.discountAmount) || 0;

        const base = quantity * unitCost;
        const taxable = Math.max(0, base - discount);

        return taxable + (taxable * tax) / 100;
    };

    const estimatedTotal = form.items.reduce(
        (total, item) => total + calculateItemTotal(item),
        0
    );

    const handleSubmit = async (event) => {
        event.preventDefault();
        setError("");

        if (!form.supplierId || !form.branchId) {
            setError("Select both supplier and branch.");
            return;
        }

        if (!form.purchaseDate) {
            setError("Select a purchase date.");
            return;
        }

        if (form.dueDate && form.dueDate < form.purchaseDate) {
            setError("Due date cannot be earlier than purchase date.");
            return;
        }

        if (form.items.length === 0) {
            setError("Add at least one purchase item.");
            return;
        }

        for (const item of form.items) {
            const quantity = Number(item.quantity);
            const unitCost = Number(item.unitCost);
            const tax = Number(item.taxPercentage);
            const discount = Number(item.discountAmount);
            const baseAmount = quantity * unitCost;

            if (!item.productId || !Number.isFinite(quantity) || quantity < 0.001 ||
                !Number.isFinite(unitCost) || unitCost < 0.01 ||
                !Number.isFinite(tax) || tax < 0 || tax > 100 ||
                !Number.isFinite(discount) || discount < 0 || discount > baseAmount) {
                setError("Check product, quantity, cost, GST and discount values. Discount cannot exceed item value.");
                return;
            }
        }

        const productIds = form.items.map((item) => item.productId);

        if (new Set(productIds).size !== productIds.length) {
            setError("A product can only appear once. Update its existing row.");
            return;
        }

        const payload = {
            supplierId: Number(form.supplierId),
            branchId: Number(form.branchId),
            supplierInvoiceNumber: form.supplierInvoiceNumber.trim(),
            purchaseDate: form.purchaseDate,
            dueDate: form.dueDate || null,
            notes: form.notes.trim(),
            items: form.items.map((item) => ({
                productId: Number(item.productId),
                quantity: Number(item.quantity),
                unitCost: Number(item.unitCost),
                taxPercentage: Number(item.taxPercentage),
                discountAmount: Number(item.discountAmount)
            }))
        };

        try {
            setSaving(true);

            await purchaseService.create(payload);

            if (onSuccess) {
                await onSuccess();
            }
        } catch (err) {
            setError(err.response?.data?.message || "Unable to create purchase.");
        } finally {
            setSaving(false);
        }
    };

    if (loadingData) {
        return <div className="purchase-state">Loading purchase options...</div>;
    }

    return (
        <form className="purchase-form" onSubmit={handleSubmit}>
            {error && (
                <div className="purchase-alert purchase-alert-error" role="alert">
                    {error}
                </div>
            )}

            <div className="purchase-form-grid">
                <div className="purchase-field">
                    <label>Supplier *</label>
                    <select name="supplierId" value={form.supplierId} onChange={updateField} required>
                        <option value="">Select supplier</option>
                        {suppliers.map((supplier) => (
                            <option key={supplier.id} value={supplier.id}>
                                {supplier.name}
                            </option>
                        ))}
                    </select>
                </div>

                <div className="purchase-field">
                    <label>Branch *</label>
                    <select name="branchId" value={form.branchId} onChange={updateField} required>
                        <option value="">Select branch</option>
                        {branches.map((branch) => (
                            <option key={branch.id} value={branch.id}>
                                {branch.name}
                            </option>
                        ))}
                    </select>
                </div>

                <div className="purchase-field">
                    <label>Supplier Invoice Number</label>
                    <input
                        name="supplierInvoiceNumber"
                        value={form.supplierInvoiceNumber}
                        onChange={updateField}
                        maxLength={100}
                        placeholder="Supplier invoice reference"
                    />
                </div>

                <div className="purchase-field">
                    <label>Purchase Date *</label>
                    <input
                        type="date"
                        name="purchaseDate"
                        value={form.purchaseDate}
                        onChange={updateField}
                        required
                    />
                </div>

                <div className="purchase-field">
                    <label>Due Date</label>
                    <input
                        type="date"
                        name="dueDate"
                        min={form.purchaseDate}
                        value={form.dueDate}
                        onChange={updateField}
                    />
                </div>

                <div className="purchase-field purchase-full-width">
                    <label>Notes</label>
                    <textarea
                        name="notes"
                        value={form.notes}
                        onChange={updateField}
                        maxLength={500}
                        rows={2}
                        placeholder="Optional purchase notes"
                    />
                </div>
            </div>

            <div className="purchase-items-heading">
                <div>
                    <h3>Purchase Items</h3>
                    <p>Add products and their purchase quantities.</p>
                </div>

                <button
                    type="button"
                    className="purchase-btn purchase-btn-secondary"
                    onClick={addItem}
                    disabled={form.items.length >= 200 || saving}
                >
                    <Plus size={16} /> Add Item
                </button>
            </div>

            {form.items.map((item, index) => (
                <div className="purchase-item-card" key={index}>
                    <div className="purchase-item-title">
                        <strong>Item {index + 1}</strong>

                        <button
                            type="button"
                            className="purchase-icon-btn purchase-icon-danger"
                            onClick={() => removeItem(index)}
                            disabled={form.items.length === 1 || saving}
                            title="Remove item"
                        >
                            <Trash2 size={16} />
                        </button>
                    </div>

                    <div className="purchase-item-grid">
                        <div className="purchase-field purchase-product-field">
                            <label>Product *</label>
                            <select
                                value={item.productId}
                                onChange={(event) => updateItem(index, "productId", event.target.value)}
                                required
                            >
                                <option value="">Select product</option>
                                {products.map((product) => (
                                    <option key={product.id} value={product.id}>
                                        {product.name} ({product.sku})
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="purchase-field">
                            <label>Quantity *</label>
                            <input
                                type="number"
                                min="0.001"
                                step="0.001"
                                value={item.quantity}
                                onChange={(event) => updateItem(index, "quantity", event.target.value)}
                                required
                            />
                        </div>

                        <div className="purchase-field">
                            <label>Unit Cost (₹) *</label>
                            <input
                                type="number"
                                min="0.01"
                                step="0.01"
                                value={item.unitCost}
                                onChange={(event) => updateItem(index, "unitCost", event.target.value)}
                                required
                            />
                        </div>

                        <div className="purchase-field">
                            <label>GST (%)</label>
                            <input
                                type="number"
                                min="0"
                                max="100"
                                step="0.01"
                                value={item.taxPercentage}
                                onChange={(event) => updateItem(index, "taxPercentage", event.target.value)}
                            />
                        </div>

                        <div className="purchase-field">
                            <label>Discount (₹)</label>
                            <input
                                type="number"
                                min="0"
                                step="0.01"
                                value={item.discountAmount}
                                onChange={(event) => updateItem(index, "discountAmount", event.target.value)}
                            />
                        </div>

                        <div className="purchase-item-estimate">
                            <span>Estimated item total</span>
                            <strong>{formatAmount(calculateItemTotal(item))}</strong>
                        </div>
                    </div>
                </div>
            ))}

            <div className="purchase-estimate">
                <span>Estimated Total</span>
                <strong>{formatAmount(estimatedTotal)}</strong>
                <small>Final totals are calculated by the backend.</small>
            </div>

            <div className="purchase-form-actions">
                <button
                    type="button"
                    className="purchase-btn purchase-btn-secondary"
                    onClick={onCancel}
                    disabled={saving}
                >
                    Cancel
                </button>

                <button
                    type="submit"
                    className="purchase-btn purchase-btn-primary"
                    disabled={saving || suppliers.length === 0 || branches.length === 0 || products.length === 0}
                >
                    {saving ? "Creating..." : "Create Purchase"}
                </button>
            </div>
        </form>
    );
}

export default PurchaseForm;
