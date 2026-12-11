
import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ChevronRight, UserX, UserCheck } from "lucide-react";
import { ErrorBox, Loading } from "../components/State.jsx";
import Toolbar from "../components/Toolbar.jsx";
import Avatar from "../components/Avatar.jsx";
import Badge from "../components/Badge.jsx";
import ConfirmDialog from "../components/ConfirmDialog.jsx";
import { api } from "../api.js";
import { inr, useFetch } from "../utils.js";

export default function CustomersPage() {
  const { data, error, loading, reload } = useFetch("/api/customers");
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [selected, setSelected] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [actionError, setActionError] = useState("");
  const navigate = useNavigate();

  const rows = useMemo(() => {
    const q = query.trim().toLowerCase();

    return (data || []).filter((c) => {
      const matchesFilter =
        filter === "ALL" ||
        (filter === "ADMIN_DEACTIVATED" && c.adminDeactivated) ||
        (filter === "BLOCKED" && c.status === "BLOCKED" && !c.adminDeactivated) ||
        (filter === "ACTIVE" && c.status === "ACTIVE" && !c.adminDeactivated);

      const matchesQuery =
        !q ||
        [c.name, c.email, c.phone, c.address].some((v) =>
          (v || "").toLowerCase().includes(q)
        );

      return matchesFilter && matchesQuery;
    });
  }, [data, query, filter]);

  if (loading && !data) return <Loading />;
  if (error) return <ErrorBox message={error} />;

  const count = (s) => data.filter((c) => c.status === s && !c.adminDeactivated).length;
  const deactivatedCount = data.filter((c) => c.adminDeactivated).length;

  const deactivate = async () => {
    if (!selected) return;

    setBusyId(selected.id);
    setActionError("");
    try {
      await api.delete(`/api/customers/${selected.id}`);
      setSelected(null);
      reload();
    } catch (e) {
      setActionError(e.message);
      throw e;
    } finally {
      setBusyId(null);
    }
  };

  const restore = async (id) => {
    setBusyId(id);
    setActionError("");
    try {
      await api.patch(`/api/customers/${id}/restore`);
      reload();
    } catch (e) {
      setActionError(e.message);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="card">
      <Toolbar
        query={query}
        onQuery={setQuery}
        placeholder="Search by name, email or phone"
        active={filter}
        onFilter={setFilter}
        filters={[
          { value: "ALL", label: "All", count: data.length },
          { value: "ACTIVE", label: "Active", count: count("ACTIVE") },
          { value: "BLOCKED", label: "Blocked", count: count("BLOCKED") },
          {
            value: "ADMIN_DEACTIVATED",
            label: "Admin deactivated",
            count: deactivatedCount,
          },
        ]}
      />

      {actionError && <div className="form-error">{actionError}</div>}

      {rows.length === 0 ? (
        <div className="empty">No customers match this filter.</div>
      ) : (
        <div className="table-wrap">
          <table className="table table-click">
            <thead>
              <tr>
                <th>Customer</th>
                <th>Phone</th>
                <th>Orders</th>
                <th>Total spent</th>
                <th>Joined</th>
                <th>Status</th>
                <th>Admin action</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((c) => (
                <tr
                  key={c.id}
                  onClick={() => navigate(`/admin/customers/${c.id}`)}
                >
                  <td>
                    <div className="person">
                      <Avatar src={c.avatar} name={c.name} />
                      <div>
                        <div className="strong">{c.name}</div>
                        <div className="muted small">{c.email}</div>
                      </div>
                    </div>
                  </td>
                  <td>{c.phone}</td>
                  <td>{c.totalOrders}</td>
                  <td className="strong">{inr(c.totalSpent)}</td>
                  <td className="muted nowrap">{c.joinedOn}</td>
                  <td>
                    <Badge value={c.status} />
                    {c.adminDeactivated && (
                      <div className="small muted">Admin deactivated</div>
                    )}
                  </td>
                  <td>
                    {c.adminDeactivated ? (
                      <button
                        className="btn btn-green btn-sm"
                        disabled={busyId === c.id}
                        onClick={(e) => {
                          e.stopPropagation();
                          restore(c.id);
                        }}
                      >
                        <UserCheck size={14} />
                        {busyId === c.id ? "Restoring..." : "Restore"}
                      </button>
                    ) : (
                      <button
                        className="btn btn-danger btn-sm"
                        disabled={busyId === c.id}
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelected(c);
                        }}
                      >
                        <UserX size={14} />
                        Deactivate
                      </button>
                    )}
                  </td>
                  <td className="chev">
                    <ChevronRight size={18} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {selected && (
        <ConfirmDialog
          title="Deactivate customer?"
          message={`This will prevent ${selected.name} from using their customer account. Their orders and history will be preserved, and you can restore the account later.`}
          confirmLabel="Deactivate customer"
          onConfirm={deactivate}
          onClose={() => setSelected(null)}
        />
      )}
    </div>
  );
}
