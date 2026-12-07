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

document.addEventListener("DOMContentLoaded",()=>{
  document.querySelectorAll("[data-profile-editor]").forEach(form=>{
    const type=form.elements.type,players=form.elements.players,roster=form.elements.rosterLimit;
    const fields=form.querySelector("[data-profile-fields]");
    const fixed={football_3:3,football_4:4,football_5:5,football_6:6,football_7:7,football_8:8,football_9:9,football_10:10,football_11:11,futsal:5,beach:5,blind:5,partially_sighted:5};
    function visible(selector,on){
      const label=form.querySelector(selector);if(!label)return;
      label.hidden=!on;const input=label.querySelector("input");if(input){input.disabled=!on;input.required=on;}
    }
    function sync(){
      const on=!!type.value;fields.hidden=!on;
      fields.querySelectorAll("input,select").forEach(e=>e.disabled=!on);
      // Legacy unclassified season keeps its original player count.
      players.disabled=false;players.required=on;players.readOnly=!!fixed[type.value];
      if(fixed[type.value])players.value=fixed[type.value];
      roster.required=on;roster.min=players.value||2;
      if(Number(roster.value)<Number(players.value))roster.value=players.value;
      visible("[data-custom-type]",on&&type.value==="custom");
      visible("[data-age-limit]",on&&form.elements.ageCategory.value!=="open");
      visible("[data-custom-audience]",on&&form.elements.audience.value==="custom");
    }
    if(!type.closest("fieldset").disabled){
      [type,players,form.elements.ageCategory,form.elements.audience].forEach(e=>e.addEventListener("change",sync));sync();
    }
    const start=form.elements.start,end=form.elements.end;start.addEventListener("change",()=>end.min=start.value);end.min=start.value;
  });

});
