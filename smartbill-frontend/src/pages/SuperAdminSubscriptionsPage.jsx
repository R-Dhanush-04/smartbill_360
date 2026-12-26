
import { useEffect, useState } from "react";
import { Search, RefreshCw, Eye, X, ChevronLeft, ChevronRight } from "lucide-react";
import superAdminSubscriptionService from "../services/superAdminSubscriptionService";
import "../styles/super-admin-subscriptions.css";

function SuperAdminSubscriptionsPage() {
    const [subscriptions, setSubscriptions] = useState([]);
    const [selectedSubscription, setSelectedSubscription] = useState(null);
    const [search, setSearch] = useState("");
    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);
    const [loading, setLoading] = useState(true);
    const [detailsLoading, setDetailsLoading] = useState(false);
    const [error, setError] = useState("");

    const loadSubscriptions = async (pageNumber = page) => {
        try {
            setLoading(true);
            setError("");

            const data = await superAdminSubscriptionService.getAllSubscriptions(pageNumber, 10);

            setSubscriptions(data.content || []);
            setTotalPages(data.totalPages || 0);
            setTotalElements(data.totalElements || 0);
            setPage(data.number ?? pageNumber);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to load subscriptions.");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        let active = true;

        const fetchSubscriptions = async () => {
            try {
                setLoading(true);
                setError("");

                const data = await superAdminSubscriptionService.getAllSubscriptions(0, 10);

                if (!active) return;

                setSubscriptions(data.content || []);
                setTotalPages(data.totalPages || 0);
                setTotalElements(data.totalElements || 0);
                setPage(data.number ?? 0);
            } catch (err) {
                if (active) {
                    setError(err.response?.data?.message || "Unable to load subscriptions.");
                }
            } finally {
                if (active) {
                    setLoading(false);
                }
            }
        };

        fetchSubscriptions();

        return () => {
            active = false;
        };
    }, []);

    const handleViewDetails = async (subscriptionId) => {
        try {
            setDetailsLoading(true);
            setError("");

            const data = await superAdminSubscriptionService.getSubscriptionById(subscriptionId);
            setSelectedSubscription(data);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to load subscription details.");
        } finally {
            setDetailsLoading(false);
        }
    };

    const filteredSubscriptions = subscriptions.filter((subscription) => {
        const searchValue = search.toLowerCase();

        return (
            String(subscription.id || "").includes(searchValue) ||
            (subscription.businessName || "").toLowerCase().includes(searchValue) ||
            (subscription.planName || "").toLowerCase().includes(searchValue) ||
            (subscription.status || "").toLowerCase().includes(searchValue)
        );
    });

    const formatDate = (date) => {
        if (!date) return "—";

        return new Date(date).toLocaleDateString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric"
        });
    };

    const formatStatus = (status) => {
        return (status || "UNKNOWN").toLowerCase().replaceAll("_", " ");
    };

    return (
        <div className="super-subscriptions-page">

            <div className="super-subscriptions-header">
                <div>
                    <span className="super-subscriptions-eyebrow">PLATFORM MANAGEMENT</span>
                    <h2>Business Subscriptions</h2>
                    <p>Monitor subscription plans and business subscription status.</p>
                </div>

                <button
                    className="super-subscriptions-refresh-btn"
                    onClick={() => loadSubscriptions(page)}
                    disabled={loading}
                >
                    <RefreshCw size={16} />
                    Refresh
                </button>
            </div>

            {error && (
                <div className="super-subscriptions-error">
                    {error}
                </div>
            )}

            <div className="super-subscriptions-summary">
                <div className="super-subscriptions-summary-card">
                    <span>Total Subscriptions</span>
                    <h3>{totalElements}</h3>
                </div>
                <div className="super-subscriptions-summary-card">
                    <span>Current Page</span>
                    <h3>{totalPages === 0 ? 0 : page + 1} / {totalPages}</h3>
                </div>
            </div>

            <div className="super-subscriptions-table-card">

                <div className="super-subscriptions-toolbar">
                    <div>
                        <h3>All Subscriptions</h3>
                        <p>View subscription information for all businesses.</p>
                    </div>

                    <div className="super-subscriptions-search">
                        <Search size={18} />
                        <input
                            type="text"
                            placeholder="Search business, plan or status..."
                            value={search}
                            onChange={(e) => setSearch(e.target.value)}
                        />
                    </div>
                </div>

                {loading ? (
                    <div className="super-subscriptions-empty">
                        Loading subscriptions...
                    </div>
                ) : filteredSubscriptions.length === 0 ? (
                    <div className="super-subscriptions-empty">
                        No subscriptions found.
                    </div>
                ) : (
                    <div className="super-subscriptions-table-wrapper">
                        <table className="super-subscriptions-table">
                            <thead>
                                <tr>
                                    <th>ID</th>
                                    <th>Business</th>
                                    <th>Plan</th>
                                    <th>Status</th>
                                    <th>Start Date</th>
                                    <th>End Date</th>
                                    <th>Auto Renew</th>
                                    <th>Action</th>
                                </tr>
                            </thead>

                            <tbody>
                                {filteredSubscriptions.map((subscription) => (
                                    <tr key={subscription.id}>
                                        <td>#{subscription.id}</td>
                                        <td>{subscription.businessName || "—"}</td>
                                        <td>{subscription.planName || "—"}</td>
                                        <td>
                                            <span className={`super-subscription-status ${String(subscription.status || "").toLowerCase().replaceAll("_", "-")}`}>
                                                {formatStatus(subscription.status)}
                                            </span>
                                        </td>
                                        <td>{formatDate(subscription.startDate)}</td>
                                        <td>{formatDate(subscription.endDate)}</td>
                                        <td>{subscription.autoRenew ? "Enabled" : "Disabled"}</td>
                                        <td>
                                            <button
                                                className="super-subscription-view-btn"
                                                onClick={() => handleViewDetails(subscription.id)}
                                                title="View subscription details"
                                            >
                                                <Eye size={16} />
                                                View
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}

                <div className="super-subscriptions-pagination">
                    <button
                        onClick={() => loadSubscriptions(page - 1)}
                        disabled={loading || page <= 0}
                    >
                        <ChevronLeft size={16} />
                        Previous
                    </button>

                    <span>Page {totalPages === 0 ? 0 : page + 1} of {totalPages}</span>

                    <button
                        onClick={() => loadSubscriptions(page + 1)}
                        disabled={loading || page + 1 >= totalPages}
                    >
                        Next
                        <ChevronRight size={16} />
                    </button>
                </div>
            </div>

            {selectedSubscription && (
                <div className="super-subscription-modal-overlay">
                    <div className="super-subscription-modal">

                        <div className="super-subscription-modal-header">
                            <div>
                                <span>SUBSCRIPTION DETAILS</span>
                                <h3>Subscription #{selectedSubscription.id}</h3>
                            </div>

                            <button onClick={() => setSelectedSubscription(null)}>
                                <X size={20} />
                            </button>
                        </div>

                        <div className="super-subscription-details-grid">
                            <div>
                                <span>Business Name</span>
                                <strong>{selectedSubscription.businessName || "—"}</strong>
                            </div>

                            <div>
                                <span>Plan Name</span>
                                <strong>{selectedSubscription.planName || "—"}</strong>
                            </div>

                            <div>
                                <span>Subscription Status</span>
                                <strong>{formatStatus(selectedSubscription.status)}</strong>
                            </div>

                            <div>
                                <span>Business ID</span>
                                <strong>{selectedSubscription.businessId || "—"}</strong>
                            </div>

                            <div>
                                <span>Plan ID</span>
                                <strong>{selectedSubscription.planId || "—"}</strong>
                            </div>

                            <div>
                                <span>Start Date</span>
                                <strong>{formatDate(selectedSubscription.startDate)}</strong>
                            </div>

                            <div>
                                <span>End Date</span>
                                <strong>{formatDate(selectedSubscription.endDate)}</strong>
                            </div>

                            <div>
                                <span>Next Billing Date</span>
                                <strong>{formatDate(selectedSubscription.nextBillingDate)}</strong>
                            </div>

                            <div>
                                <span>Auto Renewal</span>
                                <strong>{selectedSubscription.autoRenew ? "Enabled" : "Disabled"}</strong>
                            </div>
                        </div>

                        <button
                            className="super-subscription-modal-close"
                            onClick={() => setSelectedSubscription(null)}
                        >
                            Close
                        </button>

                    </div>
                </div>
            )}

            {detailsLoading && (
                <div className="super-subscription-loading">
                    Loading subscription details...
                </div>
            )}

        </div>
    );
}

export default SuperAdminSubscriptionsPage;
