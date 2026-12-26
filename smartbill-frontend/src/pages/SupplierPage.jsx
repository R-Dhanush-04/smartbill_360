
import { useCallback, useEffect, useState } from "react";
import {
  Plus,
  Search,
  Pencil,
  Trash2,
  BookOpen,
  X,
  Truck,
  Users
} from "lucide-react";

import supplierService from "../services/supplierService";
import SupplierForm from "../components/suppliers/SupplierForm";
import "../styles/suppliers.css";

function getErrorMessage(error) {
  return (
    error.response?.data?.message ||
    error.response?.data?.error ||
    error.message ||
    "Something went wrong. Please try again."
  );
}

function formatAmount(value) {
  return Number(value ?? 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
}

function formatDate(value) {
  if (!value) return "—";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "—";

  return date.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function SupplierPage() {
  const [suppliers, setSuppliers] = useState([]);
  const [search, setSearch] = useState("");

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deactivatingId, setDeactivatingId] = useState(null);

  const [pageError, setPageError] = useState("");
  const [success, setSuccess] = useState("");

  const [showForm, setShowForm] = useState(false);
  const [selectedSupplier, setSelectedSupplier] = useState(null);

  const [ledgerSupplier, setLedgerSupplier] = useState(null);
  const [ledger, setLedger] = useState([]);
  const [outstanding, setOutstanding] = useState(null);
  const [ledgerLoading, setLedgerLoading] = useState(false);

  const loadSuppliers = useCallback(async () => {
    try {
      setLoading(true);
      setPageError("");

      const data = await supplierService.getAll(search);

      setSuppliers(
        Array.isArray(data)
          ? data
          : Array.isArray(data?.content)
            ? data.content
            : []
      );
    } catch (error) {
      setPageError(getErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    let active = true;

    const fetchSuppliers = async () => {
      try {
        setLoading(true);
        setPageError("");

        const data = await supplierService.getAll(search);

        if (!active) return;

        setSuppliers(
          Array.isArray(data)
            ? data
            : Array.isArray(data?.content)
              ? data.content
              : []
        );
      } catch (error) {
        if (active) {
          setPageError(getErrorMessage(error));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchSuppliers();

    return () => {
      active = false;
    };
  }, [search]);

  const openCreateForm = () => {
    setSelectedSupplier(null);
    setShowForm(true);
    setPageError("");
    setSuccess("");
  };

  const openEditForm = (supplier) => {
    setSelectedSupplier(supplier);
    setShowForm(true);
    setPageError("");
    setSuccess("");
  };

  const closeForm = () => {
    if (saving) return;

    setShowForm(false);
    setSelectedSupplier(null);
  };

  const handleSave = async (payload) => {
    try {
      setSaving(true);
      setPageError("");
      setSuccess("");

      if (selectedSupplier) {
        await supplierService.update(selectedSupplier.id, payload);
        setSuccess("Supplier updated successfully.");
      } else {
        await supplierService.create(payload);
        setSuccess("Supplier created successfully.");
      }

      setShowForm(false);
      setSelectedSupplier(null);

      await loadSuppliers();
    } catch (error) {
      setPageError(getErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivate = async (supplier) => {
    const confirmed = window.confirm(
      `Deactivate supplier "${supplier.name}"?`
    );

    if (!confirmed) return;

    try {
      setDeactivatingId(supplier.id);
      setPageError("");
      setSuccess("");

      await supplierService.deactivate(supplier.id);

      setSuccess("Supplier deactivated successfully.");

      await loadSuppliers();
    } catch (error) {
      setPageError(getErrorMessage(error));
    } finally {
      setDeactivatingId(null);
    }
  };

  const openLedger = async (supplier) => {
    try {
      setLedgerSupplier(supplier);
      setLedger([]);
      setOutstanding(null);
      setLedgerLoading(true);
      setPageError("");

      const [ledgerData, outstandingData] = await Promise.all([
        supplierService.getLedger(supplier.id),
        supplierService.getOutstanding(supplier.id),
      ]);

      setLedger(
        Array.isArray(ledgerData)
          ? ledgerData
          : Array.isArray(ledgerData?.content)
            ? ledgerData.content
            : []
      );

      setOutstanding(outstandingData);
    } catch (error) {
      setPageError(getErrorMessage(error));
    } finally {
      setLedgerLoading(false);
    }
  };

  const closeLedger = () => {
    setLedgerSupplier(null);
    setLedger([]);
    setOutstanding(null);
    setLedgerLoading(false);
  };

  const activeCount = suppliers.filter(
    (supplier) => supplier.active
  ).length;

  return (
    <div className="supplier-page">
      {/* PAGE HEADER */}

      <div className="supplier-page-header">
        <div>
          <span className="supplier-eyebrow">
            BUSINESS MANAGEMENT
          </span>

          <h1>Suppliers</h1>

          <p>
            Manage supplier details, balances and transaction history.
          </p>
        </div>

        <button
          type="button"
          className="supplier-btn supplier-btn-primary"
          onClick={openCreateForm}
        >
          <Plus size={18} />
          Add Supplier
        </button>
      </div>

      {/* STATISTICS */}

      <div className="supplier-stats">
        <div className="supplier-stat-card supplier-stat-lavender">
          <div className="supplier-stat-icon">
            <Truck size={21} />
          </div>

          <div>
            <span>Total Suppliers</span>
            <strong>{suppliers.length}</strong>
          </div>
        </div>

        <div className="supplier-stat-card supplier-stat-mint">
          <div className="supplier-stat-icon">
            <Users size={21} />
          </div>

          <div>
            <span>Active Suppliers</span>
            <strong>{activeCount}</strong>
          </div>
        </div>
      </div>

      {/* SUPPLIER DIRECTORY */}

      <div className="supplier-content-card">
        <div className="supplier-toolbar">
          <div>
            <h2>Supplier Directory</h2>
            <p>View and manage your supplier records.</p>
          </div>

          <div className="supplier-search">
            <Search size={18} />

            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search suppliers..."
            />
          </div>
        </div>

        {pageError && (
          <div
            className="supplier-alert supplier-alert-error"
            role="alert"
          >
            {pageError}
          </div>
        )}

        {success && (
          <div className="supplier-alert supplier-alert-success">
            {success}
          </div>
        )}

        {loading ? (
          <div className="supplier-state">
            Loading suppliers...
          </div>
        ) : suppliers.length === 0 ? (
          <div className="supplier-state">
            <Truck size={34} />

            <h3>No suppliers found</h3>

            <p>Add a supplier or change your search.</p>
          </div>
        ) : (
          <div className="supplier-table-wrapper">
            <table className="supplier-table">
              <thead>
                <tr>
                  <th>Supplier</th>
                  <th>Phone</th>
                  <th>GST Number</th>
                  <th>Opening Balance</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {suppliers.map((supplier) => (
                  <tr key={supplier.id}>
                    <td>
                      <div className="supplier-name-cell">
                        <strong>{supplier.name}</strong>

                        <span>
                          {supplier.email || "No email"}
                        </span>
                      </div>
                    </td>

                    <td>{supplier.phone || "—"}</td>

                    <td>{supplier.gstNumber || "—"}</td>

                    <td className="supplier-amount">
                      ₹{formatAmount(supplier.openingBalance)}
                    </td>

                    <td>
                      <span
                        className={`supplier-status ${
                          supplier.active
                            ? "supplier-status-active"
                            : "supplier-status-inactive"
                        }`}
                      >
                        {supplier.active ? "Active" : "Inactive"}
                      </span>
                    </td>

                    <td>
                      <div className="supplier-row-actions">
                        <button
                          type="button"
                          title="View ledger"
                          onClick={() => openLedger(supplier)}
                          className="supplier-icon-btn supplier-icon-blue"
                        >
                          <BookOpen size={17} />
                        </button>

                        <button
                          type="button"
                          title="Edit supplier"
                          onClick={() => openEditForm(supplier)}
                          className="supplier-icon-btn supplier-icon-purple"
                          disabled={!supplier.active}
                        >
                          <Pencil size={17} />
                        </button>

                        <button
                          type="button"
                          title="Deactivate supplier"
                          onClick={() => handleDeactivate(supplier)}
                          className="supplier-icon-btn supplier-icon-red"
                          disabled={
                            !supplier.active ||
                            deactivatingId === supplier.id
                          }
                        >
                          <Trash2 size={17} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* CREATE / EDIT SUPPLIER MODAL */}

      {showForm && (
        <div className="supplier-modal-backdrop">
          <div className="supplier-modal">
            <div className="supplier-modal-header">
              <div>
                <h2>
                  {selectedSupplier
                    ? "Edit Supplier"
                    : "Add Supplier"}
                </h2>

                <p>
                  Enter the supplier information below.
                </p>
              </div>

              <button
                type="button"
                className="supplier-close-btn"
                onClick={closeForm}
                disabled={saving}
                aria-label="Close"
              >
                <X size={20} />
              </button>
            </div>

            <SupplierForm
              supplier={selectedSupplier}
              onSubmit={handleSave}
              onCancel={closeForm}
              loading={saving}
            />
          </div>
        </div>
      )}

      {/* SUPPLIER LEDGER MODAL */}

      {ledgerSupplier && (
        <div className="supplier-modal-backdrop">
          <div className="supplier-modal supplier-ledger-modal">
            <div className="supplier-modal-header">
              <div>
                <h2>
                  {ledgerSupplier.name} – Ledger
                </h2>

                <p>Supplier transaction history</p>
              </div>

              <button
                type="button"
                className="supplier-close-btn"
                onClick={closeLedger}
                aria-label="Close ledger"
              >
                <X size={20} />
              </button>
            </div>

            {ledgerLoading ? (
              <div className="supplier-state">
                Loading ledger...
              </div>
            ) : (
              <>
                {/* OUTSTANDING BALANCE */}

                <div className="supplier-outstanding-card">
                  <span>Outstanding Balance</span>

                  <strong>
                    ₹
                    {formatAmount(
                      typeof outstanding === "object"
                        ? outstanding?.outstandingBalance ??
                            outstanding?.balance ??
                            0
                        : outstanding
                    )}
                  </strong>
                </div>

                {/* LEDGER SUMMARY */}

                <div className="supplier-stats">
                  <div className="supplier-stat-card supplier-stat-lavender">
                    <div>
                      <span>Total Transactions</span>
                      <strong>{ledger.length}</strong>
                    </div>
                  </div>

                  <div className="supplier-stat-card supplier-stat-mint">
                    <div>
                      <span>Latest Transaction</span>
                      <strong>
                        {ledger.length > 0
                          ? formatDate(
                              ledger[0].transactionDate ||
                                ledger[0].createdAt
                            )
                          : "—"}
                      </strong>
                    </div>
                  </div>
                </div>

                {/* LEDGER TABLE */}

                {ledger.length === 0 ? (
                  <div className="supplier-state">
                    <BookOpen size={30} />

                    <h3>No ledger transactions found</h3>

                    <p>
                      Supplier transactions will appear here.
                    </p>
                  </div>
                ) : (
                  <div className="supplier-table-wrapper">
                    <table className="supplier-table">
                      <thead>
                        <tr>
                          <th>Date</th>
                          <th>Transaction</th>
                          <th>Reference</th>
                          <th>Description</th>
                          <th>Debit</th>
                          <th>Credit</th>
                          <th>Balance After</th>
                        </tr>
                      </thead>

                      <tbody>
                        {ledger.map((entry) => (
                          <tr key={entry.id}>
                            <td>
                              {formatDate(
                                entry.transactionDate ||
                                  entry.createdAt
                              )}
                            </td>

                            <td>
                              <span className="supplier-status supplier-status-active">
                                {entry.transactionType
                                  ?.replaceAll("_", " ") || "—"}
                              </span>
                            </td>

                            <td>
                              {entry.referenceNumber || "—"}
                            </td>

                            <td>
                              {entry.description || "—"}
                            </td>

                            <td className="supplier-amount">
                              ₹{formatAmount(entry.debitAmount)}
                            </td>

                            <td className="supplier-amount">
                              ₹{formatAmount(entry.creditAmount)}
                            </td>

                            <td className="supplier-amount">
                              ₹{formatAmount(entry.balanceAfter)}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}

                <div className="supplier-form-actions">
                  <button
                    type="button"
                    className="supplier-btn supplier-btn-secondary"
                    onClick={closeLedger}
                  >
                    Close
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default SupplierPage;
