import { useEffect, useState } from "react";
import {
    Search,
    RefreshCw,
    Users,
    UserCheck,
    UserX,
    ShieldCheck,
    ChevronLeft,
    ChevronRight,
    Power,
    Mail
} from "lucide-react";

import { Alert, Badge, Button, Form, Spinner, Table } from "react-bootstrap";

import superAdminUserService from "../services/superAdminUserService";
import "../styles/super-admin-users.css";

const INITIAL_FILTERS = {
    search: "",
    active: "",
    role: ""
};

const SuperAdminUsersPage = () => {
    const [users, setUsers] = useState([]);
    const [filters, setFilters] = useState(INITIAL_FILTERS);
    const [appliedFilters, setAppliedFilters] = useState(INITIAL_FILTERS);

    const [page, setPage] = useState(0);
    const [pageData, setPageData] = useState(null);

    const [loading, setLoading] = useState(true);
    const [updatingId, setUpdatingId] = useState(null);
    const [error, setError] = useState("");
    const [reloadKey, setReloadKey] = useState(0);

    useEffect(() => {
        const controller = new AbortController();

        const fetchUsers = async () => {
            setLoading(true);
            setError("");

            try {
                const response = await superAdminUserService.getUsers({
                    ...appliedFilters,
                    page,
                    size: 10
                });

                if (controller.signal.aborted) return;

                setUsers(Array.isArray(response.content) ? response.content : []);
                setPageData(response);
            } catch (err) {
                if (controller.signal.aborted) return;

                setError(
                    err.response?.data?.detail ||
                    err.response?.data?.message ||
                    "Unable to load users."
                );
            } finally {
                if (!controller.signal.aborted) {
                    setLoading(false);
                }
            }
        };

        fetchUsers();

        return () => controller.abort();
    }, [appliedFilters, page, reloadKey]);

    const handleFilterChange = (event) => {
        const { name, value } = event.target;

        setFilters((previous) => ({
            ...previous,
            [name]: value
        }));
    };

    const handleSearch = (event) => {
        event.preventDefault();

        setPage(0);
        setAppliedFilters({ ...filters });
    };

    const handleReset = () => {
        setFilters(INITIAL_FILTERS);
        setAppliedFilters(INITIAL_FILTERS);
        setPage(0);
        setReloadKey((previous) => previous + 1);
    };

    const handleRefresh = () => {
        setReloadKey((previous) => previous + 1);
    };

    const handleStatusChange = async (user) => {
        const nextStatus = !user.active;

        const confirmed = window.confirm(
            `Are you sure you want to ${nextStatus ? "activate" : "deactivate"} ${user.name}?`
        );

        if (!confirmed) return;

        setUpdatingId(user.id);
        setError("");

        try {
            await superAdminUserService.updateUserStatus(
                user.id,
                nextStatus
            );

            setReloadKey((previous) => previous + 1);
        } catch (err) {
            setError(
                err.response?.data?.detail ||
                err.response?.data?.message ||
                "Unable to update user status."
            );
        } finally {
            setUpdatingId(null);
        }
    };

    const totalUsers = pageData?.totalElements ?? 0;
    const totalPages = pageData?.totalPages ?? 0;
    const activeUsers = users.filter((user) => user.active).length;
    const inactiveUsers = users.length - activeUsers;

    return (
        <div className="super-admin-users-page">

            {/* PAGE HEADER */}
            <div className="super-admin-users-header">
                <div>
                    <span className="super-admin-users-eyebrow">
                        PLATFORM MANAGEMENT
                    </span>

                    <h2>User Management</h2>

                    <p>
                        View, search and manage platform user accounts.
                    </p>
                </div>

                <Button
                    className="super-admin-users-refresh"
                    onClick={handleRefresh}
                    disabled={loading}
                >
                    <RefreshCw size={16} />
                    Refresh
                </Button>
            </div>

            {/* SUMMARY CARDS */}
            <div className="super-admin-users-summary">

                <div className="super-admin-users-card">
                    <div className="super-admin-users-card-icon purple">
                        <Users size={21} />
                    </div>

                    <div>
                        <span>Users in current page</span>
                        <h3>{users.length}</h3>
                    </div>
                </div>

                <div className="super-admin-users-card">
                    <div className="super-admin-users-card-icon green">
                        <UserCheck size={21} />
                    </div>

                    <div>
                        <span>Active on current page</span>
                        <h3>{activeUsers}</h3>
                    </div>
                </div>

                <div className="super-admin-users-card">
                    <div className="super-admin-users-card-icon orange">
                        <UserX size={21} />
                    </div>

                    <div>
                        <span>Inactive on current page</span>
                        <h3>{inactiveUsers}</h3>
                    </div>
                </div>

                <div className="super-admin-users-card">
                    <div className="super-admin-users-card-icon blue">
                        <ShieldCheck size={21} />
                    </div>

                    <div>
                        <span>Total users</span>
                        <h3>{totalUsers}</h3>
                    </div>
                </div>

            </div>

            {/* FILTERS */}
            <div className="super-admin-users-filter-card">
                <Form onSubmit={handleSearch}>
                    <div className="super-admin-users-filters">

                        <div className="super-admin-users-search">
                            <Form.Label>Search users</Form.Label>

                            <div className="super-admin-users-search-input">
                                <Search size={17} />

                                <Form.Control
                                    type="text"
                                    name="search"
                                    placeholder="Search by name or email"
                                    value={filters.search}
                                    onChange={handleFilterChange}
                                    maxLength={150}
                                />
                            </div>
                        </div>

                        <div>
                            <Form.Label>Account status</Form.Label>

                            <Form.Select
                                name="active"
                                value={filters.active}
                                onChange={handleFilterChange}
                            >
                                <option value="">All statuses</option>
                                <option value="true">Active</option>
                                <option value="false">Inactive</option>
                            </Form.Select>
                        </div>

                        <div>
                            <Form.Label>Platform role</Form.Label>

                            <Form.Select
                                name="role"
                                value={filters.role}
                                onChange={handleFilterChange}
                            >
                                <option value="">All roles</option>
                                <option value="USER">User</option>
                                <option value="SUPER_ADMIN">Super Admin</option>
                            </Form.Select>
                        </div>

                        <div className="super-admin-users-filter-actions">
                            <Button type="submit">
                                <Search size={15} />
                                Search
                            </Button>

                            <Button
                                type="button"
                                variant="outline-secondary"
                                onClick={handleReset}
                            >
                                Reset
                            </Button>
                        </div>

                    </div>
                </Form>
            </div>

            {/* ERROR */}
            {error && (
                <Alert
                    variant="danger"
                    dismissible
                    onClose={() => setError("")}
                >
                    {error}
                </Alert>
            )}

            {/* USERS TABLE */}
            <div className="super-admin-users-table-card">

                <div className="super-admin-users-table-header">
                    <div>
                        <h5>Platform Users</h5>
                        <p>Manage registered platform accounts.</p>
                    </div>

                    <Badge bg="light" text="dark">
                        {totalUsers} users
                    </Badge>
                </div>

                <div className="table-responsive">
                    <Table hover className="super-admin-users-table">
                        <thead>
                            <tr>
                                <th>User</th>
                                <th>Email</th>
                                <th>Platform Role</th>
                                <th>Status</th>
                                <th>Created At</th>
                                <th>Action</th>
                            </tr>
                        </thead>

                        <tbody>
                            {loading ? (
                                <tr>
                                    <td colSpan="6" className="text-center py-5">
                                        <Spinner animation="border" size="sm" />
                                        <span className="ms-2">
                                            Loading users...
                                        </span>
                                    </td>
                                </tr>
                            ) : users.length === 0 ? (
                                <tr>
                                    <td colSpan="6" className="text-center py-5">
                                        No users found.
                                    </td>
                                </tr>
                            ) : (
                                users.map((user) => (
                                    <tr key={user.id}>
                                        <td>
                                            <div className="super-admin-user-name">
                                                <div className="super-admin-user-avatar">
                                                    {user.name?.charAt(0)?.toUpperCase() || "U"}
                                                </div>

                                                <div>
                                                    <strong>{user.name}</strong>
                                                    <small>#{user.id}</small>
                                                </div>
                                            </div>
                                        </td>

                                        <td>
                                            <span className="super-admin-user-email">
                                                <Mail size={14} />
                                                {user.email}
                                            </span>
                                        </td>

                                        <td>
                                            <Badge
                                                bg={user.platformRole === "SUPER_ADMIN" ? "primary" : "light"}
                                                text={user.platformRole === "SUPER_ADMIN" ? undefined : "dark"}
                                            >
                                                {user.platformRole}
                                            </Badge>
                                        </td>

                                        <td>
                                            <Badge
                                                bg={user.active ? "success" : "secondary"}
                                            >
                                                {user.active ? "Active" : "Inactive"}
                                            </Badge>
                                        </td>

                                        <td>
                                            {user.createdAt
                                                ? new Date(user.createdAt).toLocaleDateString("en-IN")
                                                : "-"}
                                        </td>

                                        <td>
                                            <Button
                                                size="sm"
                                                variant={user.active ? "outline-danger" : "outline-success"}
                                                disabled={
                                                    updatingId === user.id ||
                                                    user.platformRole === "SUPER_ADMIN"
                                                }
                                                onClick={() => handleStatusChange(user)}
                                            >
                                                {updatingId === user.id ? (
                                                    <Spinner animation="border" size="sm" />
                                                ) : (
                                                    <>
                                                        <Power size={14} />
                                                        {user.active ? "Deactivate" : "Activate"}
                                                    </>
                                                )}
                                            </Button>
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </Table>
                </div>

                {/* PAGINATION */}
                <div className="super-admin-users-pagination">
                    <span>
                        Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
                    </span>

                    <div>
                        <Button
                            variant="outline-secondary"
                            size="sm"
                            disabled={loading || page <= 0}
                            onClick={() => setPage((previous) => previous - 1)}
                        >
                            <ChevronLeft size={16} />
                            Previous
                        </Button>

                        <Button
                            variant="outline-secondary"
                            size="sm"
                            disabled={loading || page + 1 >= totalPages}
                            onClick={() => setPage((previous) => previous + 1)}
                        >
                            Next
                            <ChevronRight size={16} />
                        </Button>
                    </div>
                </div>

            </div>
        </div>
    );
};

export default SuperAdminUsersPage;