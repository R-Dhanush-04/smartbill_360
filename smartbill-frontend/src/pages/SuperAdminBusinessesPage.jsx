
import { useEffect, useState } from "react";
import {
  Building2,
  Search,
  Eye,
  Power,
  ChevronLeft,
  ChevronRight,
  RefreshCw,
  X,
} from "lucide-react";

import superAdminBusinessService from "../services/superAdminBusinessService";
import "../styles/super-admin-businesses.css";

function SuperAdminBusinessesPage() {
  const [businesses, setBusinesses] = useState([]);
  const [searchInput, setSearchInput] = useState("");
  const [appliedSearch, setAppliedSearch] = useState("");
  const [page, setPage] = useState(0);

  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [selectedBusiness, setSelectedBusiness] = useState(null);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [updatingId, setUpdatingId] = useState(null);

  const loadBusinesses = async () => {
    try {
      setLoading(true);
      setError("");

      const response = appliedSearch.trim()
        ? await superAdminBusinessService.search(
            appliedSearch.trim(),
            page
          )
        : await superAdminBusinessService.getAll(page);

      setBusinesses(response.content || []);
      setTotalPages(response.totalPages || 0);
      setTotalElements(response.totalElements || 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load businesses. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;

    const fetchBusinesses = async () => {
      try {
        setLoading(true);
        setError("");

        const response = appliedSearch.trim()
          ? await superAdminBusinessService.search(appliedSearch.trim(), page)
          : await superAdminBusinessService.getAll(page);

        if (!active) return;

        setBusinesses(response.content || []);
        setTotalPages(response.totalPages || 0);
        setTotalElements(response.totalElements || 0);
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              "Unable to load businesses. Please try again."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchBusinesses();

    return () => {
      active = false;
    };
  }, [page, appliedSearch]);

  const handleSearch = (event) => {
    event.preventDefault();
    setPage(0);
    setAppliedSearch(searchInput.trim());
  };

  const handleReset = () => {
    setSearchInput("");
    setAppliedSearch("");
    setPage(0);
  };

  const handleViewDetails = async (businessId) => {
    try {
      setDetailsLoading(true);
      setSelectedBusiness(null);

      const response =
        await superAdminBusinessService.getById(businessId);

      setSelectedBusiness(response);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load business details."
      );
    } finally {
      setDetailsLoading(false);
    }
  };

  const handleStatusChange = async (business) => {
    const nextStatus = !business.active;

    const action = nextStatus ? "activate" : "deactivate";

    const confirmed = window.confirm(
      `Are you sure you want to ${action} ${business.name}?`
    );

    if (!confirmed) return;

    try {
      setUpdatingId(business.id);
      setError("");

      const updatedBusiness =
        await superAdminBusinessService.updateStatus(
          business.id,
          nextStatus
        );

      setBusinesses((previous) =>
        previous.map((item) =>
          item.id === updatedBusiness.id
            ? updatedBusiness
            : item
        )
      );

      if (selectedBusiness?.id === updatedBusiness.id) {
        setSelectedBusiness(updatedBusiness);
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to update business status."
      );
    } finally {
      setUpdatingId(null);
    }
  };

  const formatDate = (date) => {
    if (!date) return "—";

    return new Date(date).toLocaleDateString("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric",
    });
  };

  return (
    <div className="sab-page">
      <div className="sab-header">
        <div>
          <div className="sab-heading-icon">
            <Building2 size={23} />
          </div>

          <h1>Business Management</h1>

          <p>
            View, search and manage registered businesses.
          </p>
        </div>

        <button
          className="sab-refresh-btn"
          onClick={loadBusinesses}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      <div className="sab-summary">
        <div className="sab-summary-card">
          <span>Total Businesses</span>
          <strong>{totalElements}</strong>
        </div>

        <div className="sab-summary-card">
          <span>Businesses on This Page</span>
          <strong>{businesses.length}</strong>
        </div>

        <div className="sab-summary-card">
          <span>Total Pages</span>
          <strong>{totalPages}</strong>
        </div>
      </div>

      <div className="sab-content">
        <form className="sab-search" onSubmit={handleSearch}>
          <div className="sab-search-input">
            <Search size={18} />

            <input
              type="text"
              placeholder="Search by business name or email..."
              value={searchInput}
              onChange={(event) =>
                setSearchInput(event.target.value)
              }
            />
          </div>

          <button type="submit">Search</button>

          <button
            type="button"
            className="sab-reset-btn"
            onClick={handleReset}
          >
            Reset
          </button>
        </form>

        {error && (
          <div className="sab-error">
            {error}
          </div>
        )}

        {loading ? (
          <div className="sab-message">
            Loading businesses...
          </div>
        ) : businesses.length === 0 ? (
          <div className="sab-empty">
            <Building2 size={35} />
            <h3>No businesses found</h3>
            <p>Try another search keyword.</p>
          </div>
        ) : (
          <>
            <div className="sab-table-wrapper">
              <table className="sab-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Business Name</th>
                    <th>Created Date</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>

                <tbody>
                  {businesses.map((business) => (
                    <tr key={business.id}>
                      <td>#{business.id}</td>

                      <td className="sab-business-name">
                        {business.name}
                      </td>

                      <td>{formatDate(business.createdAt)}</td>

                      <td>
                        <span
                          className={`sab-status ${
                            business.active
                              ? "sab-active"
                              : "sab-inactive"
                          }`}
                        >
                          {business.active
                            ? "Active"
                            : "Inactive"}
                        </span>
                      </td>

                      <td>
                        <div className="sab-actions">
                          <button
                            className="sab-view-btn"
                            title="View details"
                            onClick={() =>
                              handleViewDetails(business.id)
                            }
                          >
                            <Eye size={16} />
                          </button>

                          <button
                            className={
                              business.active
                                ? "sab-deactivate-btn"
                                : "sab-activate-btn"
                            }
                            title={
                              business.active
                                ? "Deactivate"
                                : "Activate"
                            }
                            disabled={updatingId === business.id}
                            onClick={() =>
                              handleStatusChange(business)
                            }
                          >
                            <Power size={16} />
                            {updatingId === business.id
                              ? "Updating..."
                              : business.active
                                ? "Deactivate"
                                : "Activate"}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="sab-pagination">
              <span>
                Page {page + 1} of {Math.max(totalPages, 1)}
              </span>

              <div>
                <button
                  disabled={page === 0}
                  onClick={() =>
                    setPage((previous) =>
                      Math.max(previous - 1, 0)
                    )
                  }
                >
                  <ChevronLeft size={17} />
                  Previous
                </button>

                <button
                  disabled={page + 1 >= totalPages}
                  onClick={() =>
                    setPage((previous) => previous + 1)
                  }
                >
                  Next
                  <ChevronRight size={17} />
                </button>
              </div>
            </div>
          </>
        )}
      </div>

      {(detailsLoading || selectedBusiness) && (
        <div
          className="sab-modal-overlay"
          onClick={() => {
            if (!detailsLoading) setSelectedBusiness(null);
          }}
        >
          <div
            className="sab-modal"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="sab-modal-header">
              <h2>Business Details</h2>

              <button
                onClick={() => setSelectedBusiness(null)}
                disabled={detailsLoading}
              >
                <X size={20} />
              </button>
            </div>

            {detailsLoading ? (
              <div className="sab-message">
                Loading details...
              </div>
            ) : (
              <>
                <div className="sab-details-grid">
                  <Detail label="Business ID" value={selectedBusiness.id} />
                  <Detail label="Business Name" value={selectedBusiness.name} />
                  <Detail label="Legal Name" value={selectedBusiness.legalName} />
                  <Detail label="GST Number" value={selectedBusiness.gstNumber} />
                  <Detail label="Phone" value={selectedBusiness.phone} />
                  <Detail label="Email" value={selectedBusiness.email} />
                  <Detail label="Address" value={selectedBusiness.address} />
                  <Detail label="State Code" value={selectedBusiness.stateCode} />
                  <Detail label="Currency" value={selectedBusiness.currencyCode} />
                  <Detail label="Time Zone" value={selectedBusiness.timeZone} />
                  <Detail
                    label="Created At"
                    value={formatDate(selectedBusiness.createdAt)}
                  />
                  <Detail
                    label="Updated At"
                    value={formatDate(selectedBusiness.updatedAt)}
                  />
                </div>

                <div className="sab-modal-footer">
                  <span
                    className={`sab-status ${
                      selectedBusiness.active
                        ? "sab-active"
                        : "sab-inactive"
                    }`}
                  >
                    {selectedBusiness.active
                      ? "Active"
                      : "Inactive"}
                  </span>

                  <button
                    className={
                      selectedBusiness.active
                        ? "sab-deactivate-btn"
                        : "sab-activate-btn"
                    }
                    disabled={updatingId === selectedBusiness.id}
                    onClick={() =>
                      handleStatusChange(selectedBusiness)
                    }
                  >
                    <Power size={16} />
                    {selectedBusiness.active
                      ? "Deactivate Business"
                      : "Activate Business"}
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

function Detail({ label, value }) {
  return (
    <div className="sab-detail-item">
      <span>{label}</span>
      <strong>{value || "—"}</strong>
    </div>
  );
}

export default SuperAdminBusinessesPage;
