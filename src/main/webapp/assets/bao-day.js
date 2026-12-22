// Bật hoặc tắt thông báo đẩy cho trình duyệt đang dùng
(async () => {
  const khung = document.querySelector('[data-bao-day]');
  if (!khung) return;
  const nut = khung.querySelector('.tgl'), ghi = khung.querySelector('[data-ghi]');
  if (!('serviceWorker' in navigator) || !('PushManager' in window)) {
    ghi.textContent = 'Trình duyệt này không hỗ trợ thông báo đẩy.';
    return;
  }
  const goc = document.body.dataset.goc;
  const dangKy = await navigator.serviceWorker.getRegistration(goc + '/');
  let sub = dangKy && await dangKy.pushManager.getSubscription();

  function ve() {
    const chan = Notification.permission === 'denied';
    nut.setAttribute('aria-checked', String(Boolean(sub)));
    nut.disabled = chan;
    ghi.textContent = chan ? 'Trình duyệt đang chặn thông báo của trang này. Hãy cho phép trong phần cài đặt trang web của trình duyệt.'
      : sub ? 'Đang bật trên trình duyệt này.' : 'Đang tắt trên trình duyệt này.';
  }
  async function luu(viec, endpoint) {
    const tra = await fetch(goc + '/thong-bao/day', { method: 'POST',
      body: new URLSearchParams({ csrf: khung.dataset.csrf, viec, endpoint }) });
    if (!tra.ok) throw new Error((await tra.json().catch(() => ({}))).loi || 'Chưa lưu được, hãy thử lại.');
  }
  async function bat() {
    if (await Notification.requestPermission() !== 'granted') throw new Error('Bạn chưa cho phép trang này gửi thông báo.');
    await navigator.serviceWorker.register(goc + '/sw.js');
    const sanSang = await navigator.serviceWorker.ready;
    const khoa = Uint8Array.from(atob(khung.dataset.khoa.replace(/-/g, '+').replace(/_/g, '/')), c => c.charCodeAt(0));
    let moi;
    try { moi = await sanSang.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: khoa }); }
    catch { throw new Error('Trình duyệt chưa kết nối được dịch vụ thông báo. Hãy thử lại sau.'); }
    try { await luu('bat', moi.endpoint); } catch (loi) { await moi.unsubscribe(); throw loi; }
    sub = moi;
  }
  async function tat() {
    await luu('tat', sub.endpoint);
    await sub.unsubscribe();
    sub = null;
  }
  nut.addEventListener('click', async () => {
    nut.disabled = true;
    try {
      const dangBat = Boolean(sub);
      await (dangBat ? tat() : bat());
      window.thongBao(dangBat ? 'Đã tắt thông báo trên trình duyệt này.' : 'Đã bật thông báo trên trình duyệt này.');
    } catch (loi) { window.thongBao(loi.message, true); }
    ve();
  });
  ve();
})();
