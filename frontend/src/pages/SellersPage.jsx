
import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Pencil, Plus, Star, UserX, UserCheck } from "lucide-react";
import { ErrorBox, Loading } from "../components/State.jsx";
import Toolbar from "../components/Toolbar.jsx";
import Avatar from "../components/Avatar.jsx";
import Badge from "../components/Badge.jsx";
import Photo from "../components/Photo.jsx";
import SellerForm from "../components/SellerForm.jsx";
import ConfirmDialog from "../components/ConfirmDialog.jsx";
import { api } from "../api.js";
import { inr, useFetch } from "../utils.js";

export default function SellersPage() {
  const { data, error, loading, reload } = useFetch("/api/sellers");
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [form, setForm] = useState(null);
  const [removing, setRemoving] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [actionError, setActionError] = useState("");
  const navigate = useNavigate();

    const rows = useMemo(() => {
    const q = query.trim().toLowerCase();

    return (data || []).filter((s) => {
      const adminDeactivated = Boolean(s.adminDeactivated);

      const matchesFilter =
        filter === "ALL" ||
        (filter === "ADMIN_DEACTIVATED" && adminDeactivated) ||
        (filter === "ACTIVE" && !adminDeactivated && s.status === "ACTIVE") ||
        (filter === "PENDING" && !adminDeactivated && s.status === "PENDING") ||
        (filter === "SUSPENDED" && !adminDeactivated && s.status === "SUSPENDED");


      const matchesQuery =
        !q ||
        [s.name, s.ownerName, s.cuisine, s.address].some((v) =>
          (v || "").toLowerCase().includes(q)
        );

      return matchesFilter && matchesQuery;
    });
  }, [data, query, filter]);

  if (loading) return <Loading />;
  if (error) return <ErrorBox message={error} />;

    const count = (st) => {
    if (st === "ADMIN_DEACTIVATED") {
      return data.filter((s) => s.adminDeactivated).length;
    }

    return data.filter(
      (s) => !s.adminDeactivated && s.status === st
    ).length;
  };

  return (
    <>
      <div className="page-actions">
        <span className="muted">
          {data.length} seller{data.length === 1 ? "" : "s"} saved in the database
        </span>
        <button className="btn btn-danger" onClick={() => setForm("new")}>
          <Plus size={16} /> Add seller
        </button>
      </div>

      <div className="card">
        <Toolbar
          query={query}
          onQuery={setQuery}
          placeholder="Search restaurant, owner or cuisine"
          active={filter}
          onFilter={setFilter}
          filters={[
            { value: "ALL", label: "All", count: data.length },
            { value: "ACTIVE", label: "Active", count: count("ACTIVE") },
            { value: "PENDING", label: "Pending", count: count("PENDING") },
            { value: "SUSPENDED", label: "Suspended", count: count("SUSPENDED") },
	    { value: "ADMIN_DEACTIVATED", label: "Admin deactivated", count: count("ADMIN_DEACTIVATED") },
          ]}
        />
      </div>
      {actionError && <ErrorBox message={actionError} />}

      {rows.length === 0 ? (
        <div className="empty">No sellers match this filter.</div>
      ) : (
        <div className="cards-grid">
          {rows.map((s) => (
            <div
              key={s.id}
              className="entity-card"
              onClick={() => navigate(`/admin/sellers/${s.id}`)}
            >
              <Photo src={s.image} alt={s.name} className="cover">
                <div className="cover-badge">
                  <Badge value={s.status} />
                </div>
                <div className={`open-pill ${s.open ? "open" : "closed"}`}>
                  {s.open ? "Open" : "Closed"}
                </div>
              </Photo>

              <div className="entity-body">
                <h3>{s.name}</h3>
                <div className="muted small">{s.cuisine}</div>

                <div className="entity-row">
                  <span className="rating">
                    <Star size={14} fill="currentColor" />{" "}
                    {s.rating > 0 ? s.rating.toFixed(1) : "New"}
                  </span>
                  <span className="muted small">{s.totalOrders} orders</span>
                  <span className="strong small">{inr(s.revenue)}</span>
                </div>

                <div className="owner">
                  <Avatar src={s.ownerAvatar} name={s.ownerName} size={26} />
                  <span className="small">{s.ownerName}</span>
                </div>

                <div
                  className="entity-actions"
                  onClick={(e) => e.stopPropagation()}
                >
                                    {!s.adminDeactivated && (<button
                    className="btn btn-outline btn-sm"
                    onClick={() => setForm(s)}
                  >
                    <Pencil size={14} /> Edit
                  </button>)}

                  {s.adminDeactivated ? (
                    <button
                      className="btn btn-green btn-sm"
                      disabled={busyId === s.id}
                      onClick={async () => {
                        setBusyId(s.id);
                        setActionError("");
                        try {
                          await api.patch(`/api/sellers/${s.id}/restore`);
                          reload();
                        } catch (err) {
                          setActionError(err.message);
                        } finally {
                          setBusyId(null);
                        }
                      }}
                    >
                      <UserCheck size={14} /> Restore
                    </button>
                  ) : !["S10", "S11"].includes(String(s.id)) ? (
                    <button
                      className="btn btn-outline btn-sm btn-delete"
                      onClick={() => setRemoving(s)}
                    >
                      <UserX size={14} /> Deactivate
                    </button>
                  ) : null}



                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {form && (
        <SellerForm
          seller={form === "new" ? null : form}
          onClose={() => setForm(null)}
          onSaved={() => {
            setForm(null);
            reload();
          }}
        />
      )}

      {removing && (
        <ConfirmDialog
          title="Deactivate seller"
          message={`Deactivate "${removing.name}"? Their account will be disabled, but their records, menu, orders and history will be preserved. You can restore the seller later.`}
          onClose={() => setRemoving(null)}
          onConfirm={async () => {
            await api.delete(`/api/sellers/${removing.id}`);
            setRemoving(null);
            reload();
          }}
        />
      )}
    </>
  );
}
