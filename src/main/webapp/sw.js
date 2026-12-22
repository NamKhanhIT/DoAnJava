// Nhận thông báo đẩy khi trang đang đóng
const goc = self.registration.scope;

self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', event => event.waitUntil(self.clients.claim()));

self.addEventListener('push', event => event.waitUntil((async () => {
  let tin = { title: 'Bạn có thông báo mới', body: 'Mở phần mềm để xem.', link: 'thong-bao' };
  try {
    const tra = await fetch(goc + 'thong-bao/moi', { credentials: 'same-origin', redirect: 'error' });
    if (tra.ok) tin = { ...tin, ...await tra.json() };
  } catch { /* đã đăng xuất hoặc mất mạng thì hiện câu chung */ }
  await self.registration.showNotification(tin.title, {
    body: tin.body, icon: goc + 'assets/img/logo-mail.png', tag: tin.id || 'doan', data: goc + tin.link.replace(/^\//, ''),
  });
})()));

self.addEventListener('notificationclick', event => {
  event.notification.close();
  event.waitUntil((async () => {
    const trang = (await self.clients.matchAll({ type: 'window' }))[0];
    if (trang) { await trang.focus(); return trang.navigate(event.notification.data); }
    return self.clients.openWindow(event.notification.data);
  })());
});
