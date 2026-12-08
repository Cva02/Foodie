import { useEffect, useState } from "react";
import {
  Store, User, Mail, Phone, MapPin, FileText,
  RefreshCw, Power, Pencil, X, Save, Camera
} from "lucide-react";
import { sellerApi, resolveAssetUrl } from "../api";
import { useToast } from "../../context.jsx";
import "../seller.css";

const EMPTY_FORM = {
  restaurantName: "",
  ownerName: "",
  phone: "",
  cuisine: "",
  address: "",
  city: "",
};

export default function ProfilePage() {
  const toast = useToast();
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [toggling, setToggling] = useState(false);
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [preview, setPreview] = useState("");
  const [selectedFile, setSelectedFile] = useState(null);

  async function loadProfile() {
    setLoading(true);
    try {
      const data = await sellerApi.getProfile();
      setProfile(data);
    } catch (error) {
      toast(error.message || "Unable to load seller profile", "error");
    } finally {
      setLoading(false);
    }
  }

  function startEditing() {
    setForm({
      restaurantName: profile.restaurantName || "",
      ownerName: profile.ownerName || "",
      phone: profile.phone || "",
      cuisine: profile.cuisine || "",
      address: profile.address || "",
      city: profile.city || "",
    });
    setPreview("");
    setSelectedFile(null);
    setEditing(true);
  }

  function cancelEditing() {
    setEditing(false);
    setPreview("");
    setSelectedFile(null);
  }

  function changeField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  function chooseImage(event) {
    const file = event.target.files?.[0];
    if (!file) return;

    if (!["image/jpeg", "image/png"].includes(file.type)) {
      toast("Please select a JPG or PNG image", "error");
      event.target.value = "";
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      toast("Restaurant image must be 5 MB or smaller", "error");
      event.target.value = "";
      return;
    }

    setSelectedFile(file);
    setPreview(URL.createObjectURL(file));
  }

  async function saveProfile(event) {
    event.preventDefault();
    setSaving(true);

    try {
      const updated = await sellerApi.updateProfile(form);
      setProfile(updated);
      setEditing(false);
      toast("Restaurant profile updated successfully", "success");

      if (selectedFile) {
        setUploading(true);
        const imageResult = await sellerApi.uploadRestaurantImage(selectedFile);
        setProfile((current) => ({
          ...current,
          restaurantImage: imageResult.imageUrl,
        }));
        toast("Restaurant photo updated successfully", "success");
      }

      setPreview("");
      setSelectedFile(null);
    } catch (error) {
      toast(error.message || "Unable to save restaurant profile", "error");
    } finally {
      setSaving(false);
      setUploading(false);
    }
  }

  async function toggleOpen() {
    if (!profile) return;
    setToggling(true);
    try {
      const updated = await sellerApi.updateAvailability(!profile.open);
      setProfile(updated);
      toast(
        updated.open
          ? "Restaurant is now OPEN for customer orders"
          : "Restaurant is now CLOSED",
        "success"
      );
    } catch (error) {
      toast(error.message || "Unable to update availability", "error");
    } finally {
      setToggling(false);
    }
  }

  useEffect(() => {
    loadProfile();
  }, []);

  useEffect(() => {
    return () => {
      if (preview) URL.revokeObjectURL(preview);
    };
  }, [preview]);

  if (loading) {
    return <main className="seller-profile-page">Loading profile...</main>;
  }

  if (!profile) {
    return (
      <main className="seller-profile-page">
        <p>Unable to load your profile.</p>
        <button className="seller-btn seller-btn-dark" onClick={loadProfile}>
          <RefreshCw size={16} /> Try Again
        </button>
      </main>
    );
  }

  const details = [
    { label: "Restaurant Name", value: profile.restaurantName, icon: Store },
    { label: "Owner Name", value: profile.ownerName, icon: User },
    { label: "Email Address", value: profile.email, icon: Mail },
    { label: "Phone Number", value: profile.phone, icon: Phone },
    { label: "Cuisine", value: profile.cuisine, icon: Store },
    { label: "Address", value: profile.address, icon: MapPin },
    { label: "City", value: profile.city, icon: MapPin },
    { label: "FSSAI Number", value: profile.fssaiNumber, icon: FileText },
  ];

  const imageSource = preview || resolveAssetUrl(profile.restaurantImage);

  return (
    <main className="seller-profile-page">
      <header className="seller-page-heading">
        <div>
          <h1>Restaurant Profile</h1>
          <p className="seller-muted">Manage your registered restaurant details.</p>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          <button className="seller-btn seller-btn-dark" onClick={loadProfile}>
            <RefreshCw size={16} /> Refresh
          </button>
          {!editing && profile.status === "ACTIVE" && (
            <button className="seller-btn seller-btn-primary" onClick={startEditing}>
              <Pencil size={16} /> Edit Profile
            </button>
          )}
        </div>
      </header>

      <section className="seller-profile-card">
        {imageSource ? (
          <img
            className="seller-profile-cover"
            src={imageSource}
            alt={profile.restaurantName || "Restaurant"}
          />
        ) : (
          <div className="seller-profile-cover" style={{
            display: "grid", placeItems: "center",
            background: "#f2f2f2", color: "#777"
          }}>
            <Store size={44} />
          </div>
        )}

        <div className="seller-profile-heading">
          <div className="seller-profile-avatar"><Store size={30} /></div>
          <div>
            <h2>{profile.restaurantName || "My Restaurant"}</h2>
            <p className="seller-muted">{profile.ownerName || "Restaurant Owner"}</p>
          </div>
          <span className={`seller-profile-status seller-profile-${(profile.status || "unknown").toLowerCase()}`}>
            {profile.status || "Unknown"}
          </span>
        </div>

        {profile.status === "SUSPENDED" && profile.statusNote && (
          <div className="seller-profile-warning">
            <strong>Account suspended</strong>
            <p>{profile.statusNote}</p>
            <small>Contact Foodie administration for assistance.</small>
          </div>
        )}

        {editing ? (
          <form onSubmit={saveProfile} style={{ padding: 24 }}>
            <h3 style={{ marginTop: 0 }}>Edit Restaurant Details</h3>

            <div style={{ marginBottom: 20 }}>
              <label className="seller-form-label">Restaurant Photo</label>
              <div style={{ display: "flex", alignItems: "center", gap: 16, flexWrap: "wrap" }}>
                {imageSource && (
                  <img
                    src={imageSource}
                    alt="Restaurant preview"
                    style={{
                      width: 150, height: 100, objectFit: "cover",
                      borderRadius: 10, border: "1px solid #ddd"
                    }}
                  />
                )}
                <label className="seller-btn seller-btn-dark" style={{ cursor: "pointer" }}>
                  <Camera size={16} /> Choose Photo
                  <input
                    type="file"
                    accept="image/jpeg,image/png"
                    onChange={chooseImage}
                    style={{ display: "none" }}
                  />
                </label>
                <small className="seller-muted">JPG or PNG, maximum 5 MB</small>
              </div>
            </div>

            <div className="seller-form-grid">
              {[
                ["restaurantName", "Restaurant Name", "text"],
                ["ownerName", "Owner Name", "text"],
                ["phone", "Phone Number", "tel"],
                ["cuisine", "Cuisine", "text"],
                ["address", "Restaurant Address", "text"],
                ["city", "City", "text"],
              ].map(([name, label, type]) => (
                <label key={name} style={{ display: "flex", flexDirection: "column", gap: 7 }}>
                  <span>{label} *</span>
                  <input
                    className="seller-input"
                    name={name}
                    type={type}
                    value={form[name]}
                    onChange={changeField}
                    required
                    maxLength={name === "address" ? 500 : 150}
                  />
                </label>
              ))}
            </div>

            <div style={{ display: "flex", gap: 10, marginTop: 22, flexWrap: "wrap" }}>
              <button
                type="submit"
                className="seller-btn seller-btn-primary"
                disabled={saving || uploading}
              >
                <Save size={16} />
                {saving ? "Saving..." : uploading ? "Uploading photo..." : "Save Changes"}
              </button>
              <button
                type="button"
                className="seller-btn seller-btn-dark"
                onClick={cancelEditing}
                disabled={saving || uploading}
              >
                <X size={16} /> Cancel
              </button>
            </div>
          </form>
        ) : (
          <div className="seller-profile-details">
            {details.map(({ label, value, icon: Icon }) => (
              <div className="seller-profile-detail" key={label}>
                <span className="seller-profile-detail-icon"><Icon size={18} /></span>
                <div>
                  <small>{label}</small>
                  <strong>{value || "Not provided"}</strong>
                </div>
              </div>
            ))}
          </div>
        )}

        <div className="seller-profile-open-status">
          <div>
            <strong>Restaurant availability</strong>
            <span className={`seller-profile-open-pill ${profile.open ? "open" : "closed"}`}>
              {profile.open ? "Open for orders" : "Closed"}
            </span>
          </div>
          <button
            type="button"
            className={`seller-btn ${profile.open ? "seller-btn-dark" : "seller-btn-primary"}`}
            onClick={toggleOpen}
            disabled={toggling || profile.status !== "ACTIVE"}
          >
            <Power size={15} />
            {toggling ? "Updating..." : profile.open ? "Close Restaurant" : "Open Restaurant"}
          </button>
        </div>
      </section>
    </main>
  );
}
