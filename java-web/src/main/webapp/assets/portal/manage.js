"use strict";
document.addEventListener("DOMContentLoaded",()=>{
  document.querySelectorAll("[data-password-toggle]").forEach(b=>b.addEventListener("click",()=>{
    const field=b.parentElement.querySelector("input"),show=field.type==="password";
    field.type=show?"text":"password";b.textContent=show?"Ẩn":"Hiện";b.setAttribute("aria-pressed",String(show));
  }));
  document.querySelectorAll("[data-close-editor]").forEach(b=>b.addEventListener("click",()=>{
    const editor=b.closest("details");if(!editor)return;
    const form=b.closest("form");if(form)form.reset();
    editor.open=false;editor.querySelector("summary")?.focus();
  }));
  document.querySelectorAll("form[data-confirm]").forEach(f=>f.addEventListener("submit",e=>{
    if(!window.confirm(f.dataset.confirm))e.preventDefault();
  }));
});
