"use strict";
document.addEventListener("DOMContentLoaded",()=>{
  const toggle=document.querySelector(".mobile-toggle"),mobile=document.getElementById("mobile-navigation");
  function closeMenu(){if(mobile){mobile.hidden=true;toggle?.setAttribute("aria-expanded","false");}}
  toggle?.addEventListener("click",()=>{mobile.hidden=!mobile.hidden;toggle.setAttribute("aria-expanded",String(!mobile.hidden));});
  document.addEventListener("keydown",e=>{if(e.key==="Escape"&&mobile&&!mobile.hidden){closeMenu();toggle.focus();}});
  window.matchMedia("(min-width:1280px)").addEventListener("change",e=>{if(e.matches)closeMenu();});
  document.querySelectorAll("[data-carousel]").forEach(root=>{
    const slides=[...root.querySelectorAll(".hero-carousel-slide")],dots=[...root.querySelectorAll(".hero-carousel-dot")];
    if(!slides.length)return;
    const reduced=window.matchMedia("(prefers-reduced-motion: reduce)");
    let active=0,paused=false,hover=false,focused=false;
    function show(i){active=(i+slides.length)%slides.length;slides.forEach((s,n)=>{s.classList.toggle("is-active",n===active);s.setAttribute("aria-hidden",String(n!==active));s.inert=n!==active;});dots.forEach((d,n)=>{d.classList.toggle("is-active",n===active);if(n===active)d.setAttribute("aria-current","true");else d.removeAttribute("aria-current");});}
    show(0);
    dots.forEach((d,i)=>d.addEventListener("click",()=>{if(i===active)paused=!paused;else {paused=false;show(i);} }));
    root.addEventListener("mouseenter",()=>hover=true);root.addEventListener("mouseleave",()=>hover=false);
    root.addEventListener("focusin",()=>focused=true);root.addEventListener("focusout",e=>{if(!root.contains(e.relatedTarget))focused=false;});
    root.addEventListener("keydown",e=>{if(e.key==="ArrowRight"||e.key==="ArrowLeft"){e.preventDefault();show(active+(e.key==="ArrowRight"?1:-1));}});
    setInterval(()=>{if(!paused&&!hover&&!focused&&!reduced.matches&&!document.hidden)show(active+1);},6500);
  });
  document.querySelectorAll("[data-tabs]").forEach(root=>{
    const buttons=[...root.querySelectorAll("[data-tab]")],panels=[...root.querySelectorAll("[data-panel]")];
    function choose(name){buttons.forEach(b=>{const on=b.dataset.tab===name;b.classList.toggle("home-filter-active",on);b.setAttribute("aria-pressed",String(on));});panels.forEach(p=>p.hidden=p.dataset.panel!==name);}
    buttons.forEach(b=>b.addEventListener("click",()=>choose(b.dataset.tab)));
    if(buttons.length)choose(buttons.find(b=>b.getAttribute("aria-pressed")==="true")?.dataset.tab||buttons[0].dataset.tab);
  });
  document.querySelectorAll("[data-filter-root]").forEach(root=>{
    const search=root.querySelector("[data-search]"),group=root.querySelector("[data-group]"),category=root.querySelector("[data-category]"),sport=root.querySelector("[data-sport]"),order=root.querySelector("[data-order]"),reset=root.querySelector("[data-reset]");
    const cards=[...root.querySelectorAll("[data-filter-item]")],counter=root.querySelector("[data-filter-count]"),empty=root.querySelector("[data-filter-empty]");
    if(group&&group.options.length===1){[...new Set(cards.map(c=>c.dataset.groupValue).filter(Boolean))].sort((a,b)=>a.localeCompare(b,"vi")).forEach(value=>group.add(new Option(value,value)));}
    const norm=s=>(s||"").normalize("NFD").replace(/\p{Diacritic}/gu,"").toLocaleLowerCase("vi").replace(/đ/g,"d");
    function filter(){const q=norm(search?.value).trim();let count=0;
      cards.forEach(c=>{const ok=(!q||norm(c.textContent).includes(q))&&(!group||!group.value||c.dataset.groupValue===group.value)&&(!category||!category.value||c.dataset.categoryValue===category.value)&&(!sport||!sport.value||c.dataset.sportValue===sport.value);c.hidden=!ok;if(ok)count++;});
      if(order&&cards.length){const parent=cards[0].parentNode;const arranged=order.value==="old"?[...cards].reverse():cards;arranged.forEach(c=>parent.append(c));}
      if(counter)counter.textContent=count+" / "+cards.length;
      if(empty)empty.hidden=count!==0;
    }
    search?.addEventListener("input",filter);group?.addEventListener("change",filter);category?.addEventListener("change",filter);order?.addEventListener("change",filter);sport?.addEventListener("change",filter);
    reset?.addEventListener("click",()=>{if(search)search.value="";if(group)group.value="";if(category)category.value="";if(order)order.value="new";if(sport)sport.value="";filter();});filter();
  });
  document.querySelector("[data-print]")?.addEventListener("click",()=>window.print());
  document.querySelectorAll(".portal-score-rail,.portal-club-rail").forEach(rail=>{
    let dir=1,last=0,hold=0,hover=false,focus=false,position=rail.scrollLeft,written=rail.scrollLeft;
    const reduced=window.matchMedia("(prefers-reduced-motion: reduce)");
    rail.addEventListener("mouseenter",()=>hover=true);rail.addEventListener("mouseleave",()=>hover=false);
    rail.addEventListener("focusin",()=>focus=true);rail.addEventListener("focusout",e=>{if(!rail.contains(e.relatedTarget))focus=false;});
    ["pointerdown","wheel","touchstart","keydown"].forEach(name=>rail.addEventListener(name,()=>hold=performance.now()+3500,{passive:true}));
    function tick(now){const dt=Math.min(50,now-last||0);last=now;const max=rail.scrollWidth-rail.clientWidth;if(rail.scrollLeft!==written)position=rail.scrollLeft;
      if(!hover&&!focus&&!reduced.matches&&!document.hidden&&now>hold&&max>2){position=Math.max(0,Math.min(max,position+dir*dt*.025));rail.scrollLeft=position;written=rail.scrollLeft;if(position<=0||position>=max){dir*=-1;hold=now+1000;}}
      requestAnimationFrame(tick);
    }requestAnimationFrame(tick);
  });
});
