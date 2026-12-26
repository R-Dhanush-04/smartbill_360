
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Search, Plus, Eye, Pencil, UserRoundX, Users, RefreshCw, X
} from "lucide-react";
import customerService from "../services/customerService";
import CustomerForm from "../components/customers/CustomerForm";
import "../styles/customers.css";

function CustomerPage() {
  const [customers, setCustomers] = useState([]);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [modal, setModal] = useState("");
  const [selectedCustomer, setSelectedCustomer] = useState(null);

  const loadCustomers = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const data = await customerService.getAll();
      setCustomers(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load customers.");
    } finally {
      setLoading(false);
    }
  }, []);

  // Initial API loading
  useEffect(() => {
    let active = true;

    const fetchCustomers = async () => {
      try {
        const data = await customerService.getAll();

        if (active) {
          setCustomers(Array.isArray(data) ? data : []);
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message || "Unable to load customers."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchCustomers();

    return () => {
      active = false;
    };
  }, []);

  const filteredCustomers = useMemo(() => {
    const term = search.trim().toLowerCase();

    return customers.filter((customer) => {
      const matchesSearch =
        !term ||
        [customer.name, customer.phone, customer.email, customer.address]
          .some((value) => String(value || "").toLowerCase().includes(term));

      const active = customer.active !== false;
      const matchesStatus =
        statusFilter === "ALL" ||
        (statusFilter === "ACTIVE" && active) ||
        (statusFilter === "INACTIVE" && !active);

      return matchesSearch && matchesStatus;
    });
  }, [customers, search, statusFilter]);

  const activeCount = customers.filter(
    (customer) => customer.active !== false
  ).length;

  const inactiveCount = customers.length - activeCount;

  const closeModal = () => {
    setModal("");
    setSelectedCustomer(null);
  };

  const handleSave = async (payload) => {
    setSaving(true);
    setError("");

    try {
      if (selectedCustomer?.id) {
        await customerService.update(selectedCustomer.id, payload);
      } else {
        await customerService.create(payload);
      }

      closeModal();
      await loadCustomers();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save customer.");
    } finally {
      setSaving(false);
    }
  };

  const openView = async (customer) => {
    setError("");

    try {
      const details = await customerService.getById(customer.id);
      setSelectedCustomer(details);
      setModal("view");
    } catch (err) {
      setError(
        err.response?.data?.message || "Unable to load customer details."
      );
    }
  };

  const openEdit = (customer) => {
    setSelectedCustomer(customer);
    setModal("edit");
  };

  const handleDeactivate = async (customer) => {
    if (customer.active === false) return;

    const confirmed = window.confirm(
      `Deactivate customer ${customer.name}?`
    );

    if (!confirmed) return;

    setError("");

    try {
      await customerService.deactivate(customer.id);
      await loadCustomers();
    } catch (err) {
      setError(
        err.response?.data?.message || "Unable to deactivate customer."
      );
    }
  };

  return (
    <div className="customer-page">
      <div className="customer-header">
        <div>
          <span className="customer-eyebrow">BUSINESS MANAGEMENT</span>
          <h1>Customers</h1>
          <p>Manage customer profiles and contact information.</p>
        </div>

        <div className="customer-header-actions">
          <button
            className="customer-btn customer-btn-light"
            onClick={loadCustomers}
            disabled={loading}
          >
            <RefreshCw size={16} /> Refresh
          </button>

          <button
            className="customer-btn customer-btn-primary"
            onClick={() => {
              setSelectedCustomer(null);
              setModal("create");
            }}
          >
            <Plus size={17} /> Add Customer
          </button>
        </div>
      </div>

      {error && <div className="customer-alert">{error}</div>}

      <div className="customer-stats">
        <div className="customer-stat-card">
          <div className="customer-stat-icon customer-stat-purple">
            <Users size={21} />
          </div>
          <div>
            <span>Total Customers</span>
            <strong>{customers.length}</strong>
          </div>
        </div>

        <div className="customer-stat-card">
          <div className="customer-stat-icon customer-stat-green">
            <Users size={21} />
          </div>
          <div>
            <span>Active Customers</span>
            <strong>{activeCount}</strong>
          </div>
        </div>

        <div className="customer-stat-card">
          <div className="customer-stat-icon customer-stat-orange">
            <UserRoundX size={21} />
          </div>
          <div>
            <span>Inactive Customers</span>
            <strong>{inactiveCount}</strong>
          </div>
        </div>
      </div>

      <div className="customer-toolbar">
        <div className="customer-search">
          <Search size={18} />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search name, phone or email..."
          />
        </div>

        <select
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
          aria-label="Filter customer status"
        >
          <option value="ALL">All customers</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>

        <span className="customer-result-count">
          {filteredCustomers.length} result(s)
        </span>
      </div>

      <div className="customer-table-wrap">
        {loading ? (
          <div className="customer-empty">Loading customers...</div>
        ) : filteredCustomers.length === 0 ? (
          <div className="customer-empty">
            {search || statusFilter !== "ALL"
              ? "No matching customers found."
              : "No customers available. Add your first customer."}
          </div>
        ) : (
          <table className="customer-table">
            <thead>
              <tr>
                <th>Customer</th>
                <th>Phone</th>
                <th>Email</th>
                <th>Status</th>
                <th>Created</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredCustomers.map((customer) => (
                <tr key={customer.id}>
                  <td>
                    <div className="customer-person">
                      <div className="customer-avatar">
                        {(customer.name || "C").charAt(0).toUpperCase()}
                      </div>
                      <div>
                        <strong>{customer.name}</strong>
                        <small>
                          {customer.address || "Address not provided"}
                        </small>
                      </div>
                    </div>
                  </td>

                  <td>{customer.phone || "—"}</td>
                  <td>{customer.email || "—"}</td>

                  <td>
                    <span
                      className={
                        customer.active === false
                          ? "customer-status customer-status-inactive"
                          : "customer-status customer-status-active"
                      }
                    >
                      {customer.active === false ? "Inactive" : "Active"}
                    </span>
                  </td>

                  <td>
                    {customer.createdAt
                      ? new Date(customer.createdAt).toLocaleDateString("en-IN")
                      : "—"}
                  </td>

                  <td>
                    <div className="customer-actions">
                      <button
                        title="View"
                        onClick={() => openView(customer)}
                      >
                        <Eye size={17} />
                      </button>

                      <button
                        title="Edit"
                        onClick={() => openEdit(customer)}
                      >
                        <Pencil size={17} />
                      </button>

                      {customer.active !== false && (
                        <button
                          title="Deactivate"
                          className="customer-danger-action"
                          onClick={() => handleDeactivate(customer)}
                        >
                          <UserRoundX size={17} />
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {modal && (
        <div
          className="customer-modal-backdrop"
          onMouseDown={closeModal}
        >
          <div
            className="customer-modal"
            onMouseDown={(event) => event.stopPropagation()}
          >
            <div className="customer-modal-header">
              <div>
                <h2>
                  {modal === "create"
                    ? "Add Customer"
                    : modal === "edit"
                      ? "Edit Customer"
                      : "Customer Details"}
                </h2>

                <p>
                  {modal === "view"
                    ? "Customer profile information"
                    : "Enter customer information below."}
                </p>
              </div>

              <button className="customer-close" onClick={closeModal}>
                <X size={20} />
              </button>
            </div>

            {modal === "view" ? (
              <div className="customer-details">
                <div>
                  <span>Name</span>
                  <strong>{selectedCustomer?.name || "—"}</strong>
                </div>

                <div>
                  <span>Phone</span>
                  <strong>{selectedCustomer?.phone || "—"}</strong>
                </div>

                <div>
                  <span>Email</span>
                  <strong>{selectedCustomer?.email || "—"}</strong>
                </div>

                <div>
                  <span>Address</span>
                  <strong>{selectedCustomer?.address || "—"}</strong>
                </div>

                <div>
                  <span>GST Number</span>
                  <strong>{selectedCustomer?.gstNumber || "—"}</strong>
                </div>

                <div>
                  <span>State Code</span>
                  <strong>{selectedCustomer?.stateCode || "—"}</strong>
                </div>

                <div>
                  <span>Status</span>
                  <strong>
                    {selectedCustomer?.active === false ? "Inactive" : "Active"}
                  </strong>
                </div>

                <div>
                  <span>Created At</span>
                  <strong>
                    {selectedCustomer?.createdAt
                      ? new Date(selectedCustomer.createdAt).toLocaleString("en-IN")
                      : "—"}
                  </strong>
                </div>
              </div>
            ) : (
              <CustomerForm
                customer={modal === "edit" ? selectedCustomer : null}
                onSubmit={handleSave}
                onCancel={closeModal}
                loading={saving}
              />
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default CustomerPage;
