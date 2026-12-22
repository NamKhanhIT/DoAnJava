// Xem trước tệp: ảnh và PDF hiện nguyên bản, Word và .txt hiện phần chữ
(() => {
  const goc = document.body.dataset.goc || '';
  const duoi = (ten) => ten.slice(ten.lastIndexOf('.') + 1).toLowerCase();
  const ANH = ['png', 'jpg', 'jpeg', 'gif', 'webp'];
  const the = (ten, chu, lop) => Object.assign(document.createElement(ten), { textContent: chu || '', className: lop || '' });
  let hop, link;

  function moHop(ten) {
    if (!hop) {
      hop = the('dialog', '', 'xem-tep');
      hop.innerHTML = `<div class="xem-dau"><h2></h2><button class="btn btn-g btn-ic" type="button" aria-label="Đóng"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></button></div><div class="xem-than"></div>`;
      hop.querySelector('button').addEventListener('click', () => hop.close());
      hop.addEventListener('click', (e) => { if (e.target === hop) hop.close(); });
      hop.addEventListener('close', () => { URL.revokeObjectURL(link); hop.querySelector('.xem-than').replaceChildren(); });
      document.body.append(hop);
    }
    hop.querySelector('h2').textContent = ten;
    const than = hop.querySelector('.xem-than');
    than.replaceChildren(the('p', 'Đang mở tệp', 'muted'));
    if (!hop.open) hop.showModal();
    return than;
  }

  // Tệp Word: dựng lại lề, căn chỉnh, cỡ chữ và bảng như trên giấy A4
  const CANH = { center: 'center', right: 'right', end: 'right', both: 'justify', distribute: 'justify' };
  function khoiWord(k) {
    if (k.bang) {
      const bang = the('table', '', k.vien ? '' : 'khong-vien'), tong = k.rong.reduce((a, b) => a + b, 0);
      if (tong) {
        const cot = document.createElement('colgroup');
        k.rong.forEach((r) => { const c = document.createElement('col'); c.style.width = (r * 100 / tong).toFixed(1) + '%'; cot.append(c); });
        bang.append(cot);
      }
      k.bang.forEach((h) => { const tr = bang.insertRow(); h.forEach((o) => { const td = tr.insertCell(); td.colSpan = o.gop; td.append(...o.khoi.map(khoiWord)); }); });
      return bang;
    }
    const p = document.createElement('p'), s = p.style;
    s.textAlign = CANH[k.canh] || 'left';
    s.textIndent = k.dau + 'pt';
    s.margin = `${k.truoc}pt ${k.phai}pt ${k.sau}pt ${k.trai}pt`;
    if (k.ke) s.borderTop = '1px solid #000';
    k.chu.forEach((c) => {
      const n = the('span', c.chu);
      n.style.fontSize = c.co + 'pt';
      if (c.dam) n.style.fontWeight = '700';
      if (c.nghieng) n.style.fontStyle = 'italic';
      if (c.gach) n.style.textDecoration = 'underline';
      if (c.hoa) n.style.textTransform = 'uppercase';
      p.append(n);
    });
    if (!k.chu.length && !k.ke) p.append(document.createElement('br'));
    return p;
  }

  // Có cách trình bày thì dựng như trên giấy, không thì chỉ hiện phần chữ
  function trangGiay(doan, word) {
    if (word && doan.length) {
      const a4 = the('div', '', 'giay giay-word');
      a4.style.padding = word.le.map((mm) => `min(${mm}mm, ${(mm / 2.1).toFixed(1)}%)`).join(' ');
      a4.append(...word.khoi.map(khoiWord));
      return a4;
    }
    const giay = the('div', '', 'giay');
    if (!doan.length) giay.append(the('p', 'Tệp này không có chữ để đọc, có thể là bản quét từ giấy.', 'muted'));
    doan.forEach((d) => {
      if (!d.bang.length) { giay.append(the('p', d.chu, `${d.dam ? 'dam ' : ''}${d.giua ? 'giua' : ''}`)); return; }
      const bang = the('table');
      d.bang.forEach((hang) => { const tr = bang.insertRow(); hang.forEach((o) => { tr.insertCell().textContent = o; }); });
      giay.append(bang);
    });
    return giay;
  }

  function khungGoc(ten, blob) {
    URL.revokeObjectURL(link);
    const pdf = duoi(ten) === 'pdf';
    link = URL.createObjectURL(pdf ? new Blob([blob], { type: 'application/pdf' }) : blob);
    return Object.assign(document.createElement(pdf ? 'iframe' : 'img'), pdf ? { src: link, title: ten } : { src: link, alt: ten });
  }

  async function goi(url, tuyChon) {
    let traLoi;
    try { traLoi = await fetch(goc + url, tuyChon); } catch { throw new Error('Chưa kết nối được máy chủ.'); }
    if (traLoi.redirected) { location.assign(traLoi.url); throw new Error('Phiên đăng nhập đã hết.'); }
    if ((traLoi.headers.get('Content-Type') || '').includes('json')) {
      const du = await traLoi.json();
      if (du.loi) throw new Error(du.loi);
      return du;
    }
    if (!traLoi.ok) throw new Error('Không mở được tệp này.');
    return traLoi.blob();
  }

  // Gửi tệp trên máy lên để máy chủ đọc chữ; tệp không được lưu lại
  function docThu(file) {
    if (file.size > 5 * 1024 * 1024) return Promise.reject(new Error(`Tệp ${file.name} lớn hơn 5 MB.`));
    const du = new FormData();
    du.append('csrf', document.querySelector('input[name=csrf]').value);
    du.append('file', file);
    return goi('/tep/doc', { method: 'POST', body: du });
  }

  async function noiDung(ten, { file, id }) {
    if (ANH.includes(duoi(ten)) || duoi(ten) === 'pdf') return khungGoc(ten, file || await goi('/tep?id=' + encodeURIComponent(id)));
    if (!['docx', 'txt', 'csv'].includes(duoi(ten))) return the('p', 'Loại tệp này chưa xem trước được. Hãy tải về để mở.', 'muted');
    const kq = file ? await docThu(file) : await goi('/tep/xem?id=' + encodeURIComponent(id));
    return trangGiay(kq.doan, kq.giay);
  }

  async function xem(ten, nguon) {
    const than = moHop(ten);
    try { than.replaceChildren(await noiDung(ten, nguon)); } catch (loi) { than.replaceChildren(the('p', loi.message, 'do')); }
  }

  // Văn bản trong kho: thông tin chính, nội dung và tệp đầu tiên
  async function xemVanBan(id) {
    const than = moHop('Xem trước văn bản');
    try {
      const vb = await goi('/tep/xem?vb=' + encodeURIComponent(id));
      hop.querySelector('h2').textContent = vb.ten;
      const dau = the('div', '', 'xem-tt');
      dau.append(the('p', [vb.so, vb.coQuan === '{ORG}' ? '' : vb.coQuan, vb.ngay].filter(Boolean).join(', '), 'muted'));
      if (vb.noiDung) dau.append(the('p', vb.noiDung, 'chu'));
      than.replaceChildren(dau);
      const tep = vb.tep.find((t) => t.stored);
      if (tep) than.append(the('h3', tep.name), await noiDung(tep.name, tep));
      else than.append(the('p', 'Văn bản này chưa có tệp đính kèm.', 'muted'));
    } catch (loi) { than.replaceChildren(the('p', loi.message, 'do')); }
  }

  document.addEventListener('click', (e) => {
    const tep = e.target.closest('[data-xem-tep]');
    if (tep) { e.preventDefault(); xem(tep.dataset.ten, { id: tep.dataset.xemTep }); return; }
    const vb = e.target.closest('[data-xem-vb]');
    if (vb) { e.preventDefault(); xemVanBan(vb.dataset.xemVb); }
  });
  // Trả lời của trợ lý về một tệp: thông tin chính, nhiệm vụ và đoạn khớp với câu hỏi
  const boDau = (s) => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/gi, 'd').toLowerCase();
  const TU_CHUNG = ['xem', 'giup', 'toi', 'cac', 'tep', 'dinh', 'kem', 'nay', 'trong', 'cho', 'cua', 'la', 'gi', 'co', 'nao', 'va', 'khi', 'hay', 'van', 'ban', 'noi', 'dung', 'tom', 'tat', 'file', 'anh'];
  async function traLoi(file, cau) {
    if (ANH.includes(duoi(file.name))) return { chu: `Đã nhận ảnh ${file.name}. Trợ lý hiện được ảnh nhưng chưa đọc được chữ trong ảnh, bạn gửi tệp Word hoặc PDF để tra nội dung.`, viec: [], doan: [] };
    if (!['docx', 'txt', 'csv', 'pdf'].includes(duoi(file.name))) return { chu: `Chưa đọc được loại tệp của ${file.name}. Trợ lý đọc được Word (.docx), PDF và .txt.`, viec: [], doan: [] };
    const { doan, vb } = await docThu(file);
    if (!doan.length) return { chu: `${file.name} là bản quét từ giấy nên không có chữ để đọc.`, viec: [], doan: [] };
    const ngay = (d) => d.slice(0, 10).split('-').reverse().join('/');
    const y = [[vb.loai, vb.so].filter(Boolean).join(' '), vb.coQuan, vb.ngay && 'ngày ' + ngay(vb.ngay)].filter(Boolean).join(', ');
    const tu = [...new Set(boDau(cau || '').split(/[^a-z0-9]+/).filter((t) => t.length > 1 && !TU_CHUNG.includes(t)))];
    const dong = doan.flatMap((d) => (d.bang.length ? d.bang.map((h) => h.join(' | ')) : [d.chu]));
    const khop = tu.length ? dong.map((d) => ({ d, n: tu.filter((t) => boDau(d).split(/[^a-z0-9]+/).includes(t)).length }))
      .filter((k) => k.n >= Math.max(1, Math.ceil(tu.length / 2))).sort((a, b) => b.n - a.n).slice(0, 3).map((k) => k.d.slice(0, 300)) : [];
    return {
      chu: `${file.name}: ${y || 'tài liệu không có phần số hiệu, cơ quan'}.${vb.trichYeu ? ' ' + vb.trichYeu + '.' : ''}${vb.han ? ' Hạn ' + ngay(vb.han) + '.' : ''}`
        + (vb.viec.length ? ` Có ${vb.viec.length} nhiệm vụ.` : ''),
      viec: vb.viec.map((v) => v.ten.replace(/\.$/, '') + (v.han && !v.ten.includes(ngay(v.han)) ? ', hạn ' + ngay(v.han) : '')), doan: khop,
    };
  }

  window.xemTep = { xem, docThu, noiDung, trangGiay, duoi, traLoi };
})();
