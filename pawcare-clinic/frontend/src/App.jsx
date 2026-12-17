import { useEffect, useState } from "react";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

function formatVnd(amount) {
  return `${Number(amount || 0).toLocaleString("vi-VN")} VND`;
}

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [reportDate, setReportDate] = useState("2026-12-26");
  const [banner, setBanner] = useState(null);

  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [newCheckInDate, setNewCheckInDate] = useState("");
  const [historyStay, setHistoryStay] = useState(null);
  const [historyLogs, setHistoryLogs] = useState([]);

  async function loadStays(nextPetName = petNameFilter, nextStatus = statusFilter) {
    const params = new URLSearchParams();
    if (nextPetName.trim()) params.set("petName", nextPetName);
    if (nextStatus) params.set("status", nextStatus);
    const query = params.toString() ? `?${params.toString()}` : "";
    try {
      const res = await fetch(`/api/stays${query}`);
      const data = await res.json();
      if (!res.ok) {
        setBanner({ type: "err", text: data.error || "Không thể tải danh sách đơn." });
        return;
      }
      setStays(data);
    } catch {
      setBanner({ type: "err", text: "Không thể kết nối Backend khi tải danh sách đơn." });
    }
  }

  useEffect(() => {
    fetch("/api/health")
      .then((res) => res.json())
      .then((data) => setToday(data.today || "2026-12-20"))
      .catch(() => setBanner({ type: "err", text: "Chưa kết nối được Backend tại cổng 8080." }));
    loadStays("", "");
  }, []);

  async function handleCreateStay(e) {
    e.preventDefault();
    setBanner(null);
    try {
      const res = await fetch("/api/stays", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          petName: form.petName,
          ownerName: form.ownerName,
          kennelType: form.kennelType,
          checkInDate: form.checkInDate,
          nights: Number(form.nights),
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        setBanner({ type: "err", text: data.error || "Tạo đơn thất bại." });
        return;
      }
      setBanner({
        type: "ok",
        text: `Đã tạo đơn #${data.id} cho ${data.petName} (${formatVnd(data.totalPrice)}).`,
      });
      setForm(INITIAL_FORM);
      await loadStays();
    } catch {
      setBanner({ type: "err", text: "Lỗi kết nối khi tạo đơn." });
    }
  }

  async function handleCancelStay(stay) {
    setBanner(null);
    try {
      const res = await fetch(`/api/stays/${stay.id}/cancel`, { method: "POST" });
      const data = await res.json();
      if (!res.ok) {
        setBanner({ type: "err", text: data.error || "Huỷ đơn thất bại." });
        return;
      }
      setBanner({ type: "ok", text: `Đã huỷ đơn #${data.id} (${data.petName}).` });
      await loadStays();
    } catch {
      setBanner({ type: "err", text: "Lỗi kết nối khi huỷ đơn." });
    }
  }

  function openReschedule(stay) {
    setRescheduleTarget(stay);
    setNewCheckInDate(stay.checkInDate);
    setBanner(null);
  }

  async function handleRescheduleSubmit(e) {
    e.preventDefault();
    if (!rescheduleTarget) return;
    setBanner(null);
    try {
      const res = await fetch(`/api/stays/${rescheduleTarget.id}/reschedule`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ newCheckInDate }),
      });
      const data = await res.json();
      if (!res.ok) {
        setBanner({ type: "err", text: data.error || "Đổi lịch thất bại." });
        return;
      }
      setBanner({
        type: "ok",
        text: `Đã đổi lịch đơn #${data.stay.id} sang ${data.stay.checkInDate}. Phí lần đổi này: ${formatVnd(data.fee)}.`,
      });
      setHistoryStay(data.stay);
      setHistoryLogs(data.history || []);
      setRescheduleTarget(null);
      await loadStays();
    } catch {
      setBanner({ type: "err", text: "Lỗi kết nối khi đổi lịch." });
    }
  }

  async function handleViewHistory(stay) {
    setBanner(null);
    try {
      const res = await fetch(`/api/stays/${stay.id}/reschedules`);
      const data = await res.json();
      if (!res.ok) {
        setBanner({ type: "err", text: data.error || "Không thể tải lịch sử đổi lịch." });
        return;
      }
      setHistoryStay(stay);
      setHistoryLogs(data);
    } catch {
      setBanner({ type: "err", text: "Lỗi kết nối khi tải lịch sử đổi lịch." });
    }
  }

  function notifyNotConnected(featureName) {
    setBanner({
      type: "err",
      text: `Chức năng "${featureName}" sẽ được ghép nối ở bước tiếp theo.`,
    });
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreateStay}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <div className="filter-row">
          <input
            placeholder="Tìm theo tên thú cưng..."
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
          />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="button" onClick={() => loadStays(petNameFilter, statusFilter)}>
            Lọc
          </button>
        </div>

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Thú cưng</th>
              <th>Chủ nuôi</th>
              <th>Chuồng</th>
              <th>Ngày nhận</th>
              <th>Số đêm</th>
              <th>Tổng tiền</th>
              <th>Phí đổi</th>
              <th>Số lần đổi</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {stays.length === 0 ? (
              <tr>
                <td colSpan="11">Không có đơn lưu trú nào phù hợp.</td>
              </tr>
            ) : (
              stays.map((stay) => (
                <tr key={stay.id}>
                  <td>{stay.id}</td>
                  <td>{stay.petName}</td>
                  <td>{stay.ownerName}</td>
                  <td>{stay.kennelType}</td>
                  <td>{stay.checkInDate}</td>
                  <td>{stay.nights}</td>
                  <td>{formatVnd(stay.totalPrice)}</td>
                  <td>{formatVnd(stay.totalFee)}</td>
                  <td>{stay.rescheduleCount || 0}</td>
                  <td>{stay.status}</td>
                  <td>
                    {stay.status === "BOOKED" && (
                      <>
                        <button
                          type="button"
                          className="secondary"
                          onClick={() => openReschedule(stay)}
                        >
                          Đổi lịch
                        </button>
                        <button type="button" onClick={() => handleCancelStay(stay)}>
                          Huỷ đơn
                        </button>
                      </>
                    )}
                    <button
                      type="button"
                      className="secondary"
                      onClick={() => handleViewHistory(stay)}
                      style={{ marginLeft: "4px" }}
                    >
                      Lịch sử
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {rescheduleTarget && (
        <div className="card">
          <h3>
            Đổi ngày nhận chuồng — Đơn #{rescheduleTarget.id} ({rescheduleTarget.petName}, ngày cũ:{" "}
            {rescheduleTarget.checkInDate})
          </h3>
          <form className="filter-row" onSubmit={handleRescheduleSubmit}>
            <input
              type="date"
              value={newCheckInDate}
              onChange={(e) => setNewCheckInDate(e.target.value)}
              required
            />
            <button type="submit">Xác nhận đổi lịch</button>
            <button
              type="button"
              className="secondary"
              onClick={() => setRescheduleTarget(null)}
            >
              Đóng
            </button>
          </form>
        </div>
      )}

      {historyStay && (
        <div className="card">
          <h3>
            Lịch sử đổi lịch — Đơn #{historyStay.id} ({historyStay.petName})
          </h3>
          {historyLogs.length === 0 ? (
            <p>Đơn này chưa có lần đổi lịch nào.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th>
                  <th>Ngày cũ</th>
                  <th>Ngày mới</th>
                  <th>Số ngày báo trước</th>
                  <th>Phí đổi</th>
                  <th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyLogs.map((item, idx) => (
                  <tr key={item.id}>
                    <td>{idx + 1}</td>
                    <td>{item.oldCheckInDate}</td>
                    <td>{item.newCheckInDate}</td>
                    <td>{item.leadDays}</td>
                    <td>{formatVnd(item.fee)}</td>
                    <td>{item.changedAt}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div style={{ marginTop: "10px" }}>
            <button type="button" className="secondary" onClick={() => setHistoryStay(null)}>
              Đóng lịch sử
            </button>
          </div>
        </div>
      )}

      <div className="card">
        <h3>Báo cáo công suất và doanh thu theo ngày</h3>
        <div className="filter-row">
          <input type="date" value={reportDate} onChange={(e) => setReportDate(e.target.value)} />
          <button type="button" onClick={() => notifyNotConnected("Báo cáo ngày")}>
            Xem báo cáo
          </button>
        </div>
      </div>
    </div>
  );
}
