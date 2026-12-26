import { useState } from "react";

const initialForm = {
  name: "",
  phone: "",
  email: "",
  address: "",
  gstNumber: "",
  openingBalance: "0",
};

function SupplierForm({
  supplier,
  onSubmit,
  onCancel,
  loading
}) {
  return (
    <SupplierFormContent
      key={supplier?.id ?? "new-supplier"}
      supplier={supplier}
      onSubmit={onSubmit}
      onCancel={onCancel}
      loading={loading}
    />
  );
}

function SupplierFormContent({
  supplier,
  onSubmit,
  onCancel,
  loading
}) {
  const [form, setForm] = useState(() => ({
    ...initialForm,
    ...(supplier
      ? {
          name: supplier.name || "",
          phone: supplier.phone || "",
          email: supplier.email || "",
          address: supplier.address || "",
          gstNumber: supplier.gstNumber || "",
          openingBalance: String(
            supplier.openingBalance ?? 0
          ),
        }
      : {}),
  }));

  const [error, setError] = useState("");

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]:
        name === "gstNumber"
          ? value.toUpperCase()
          : value,
    }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();

    if (!form.name.trim()) {
      setError("Supplier name is required.");
      return;
    }

    const openingBalance = Number(form.openingBalance);

    if (
      !supplier &&
      (
        form.openingBalance.trim() === "" ||
        !Number.isFinite(openingBalance) ||
        openingBalance < 0
      )
    ) {
      setError("Enter a valid non-negative opening balance.");
      return;
    }

    const gstNumber = form.gstNumber.trim();

    if (
      gstNumber &&
      !/^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/.test(
        gstNumber
      )
    ) {
      setError("Enter a valid GSTIN.");
      return;
    }

    const payload = {
      name: form.name.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
      address: form.address.trim(),
      gstNumber,
    };

    if (!supplier) {
      payload.openingBalance = openingBalance;
    }

    setError("");
    onSubmit(payload);
  };

  return (
    <form className="supplier-form" onSubmit={handleSubmit}>
      <div className="supplier-form-grid">
        <div className="supplier-field">
          <label htmlFor="supplier-name">
            Supplier Name *
          </label>
          <input
            id="supplier-name"
            name="name"
            value={form.name}
            onChange={handleChange}
            maxLength={150}
            required
            disabled={loading}
            placeholder="Enter supplier name"
          />
        </div>

        <div className="supplier-field">
          <label htmlFor="supplier-phone">Phone</label>
          <input
            id="supplier-phone"
            name="phone"
            value={form.phone}
            onChange={handleChange}
            disabled={loading}
            placeholder="Enter phone number"
          />
        </div>

        <div className="supplier-field">
          <label htmlFor="supplier-email">Email</label>
          <input
            id="supplier-email"
            name="email"
            type="email"
            value={form.email}
            onChange={handleChange}
            disabled={loading}
            placeholder="Enter email address"
          />
        </div>

        <div className="supplier-field">
          <label htmlFor="supplier-gst">GST Number</label>
          <input
            id="supplier-gst"
            name="gstNumber"
            value={form.gstNumber}
            onChange={handleChange}
            maxLength={15}
            disabled={loading}
            placeholder="Enter GSTIN"
          />
        </div>

        <div className="supplier-field supplier-full-width">
          <label htmlFor="supplier-address">Address</label>
          <textarea
            id="supplier-address"
            name="address"
            value={form.address}
            onChange={handleChange}
            rows={3}
            disabled={loading}
            placeholder="Enter supplier address"
          />
        </div>

        <div className="supplier-field">
          <label htmlFor="supplier-opening-balance">
            Opening Balance
          </label>

          <input
            id="supplier-opening-balance"
            name="openingBalance"
            type="number"
            min="0"
            step="0.01"
            value={form.openingBalance}
            onChange={handleChange}
            disabled={loading || Boolean(supplier)}
            readOnly={Boolean(supplier)}
            placeholder="0.00"
          />

          {supplier && (
            <small>
              Opening balance cannot be changed while editing.
            </small>
          )}
        </div>
      </div>

      {error && (
        <p className="supplier-form-error" role="alert">
          {error}
        </p>
      )}

      <div className="supplier-form-actions">
        <button
          type="button"
          className="supplier-btn supplier-btn-secondary"
          onClick={onCancel}
          disabled={loading}
        >
          Cancel
        </button>

        <button
          type="submit"
          className="supplier-btn supplier-btn-primary"
          disabled={loading}
        >
          {loading
            ? "Saving..."
            : supplier
              ? "Update Supplier"
              : "Save Supplier"}
        </button>
      </div>
    </form>
  );
}

export default SupplierForm;