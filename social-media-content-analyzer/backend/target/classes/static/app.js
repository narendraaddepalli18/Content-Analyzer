const $ = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];

const icons = {
 upload:`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 16V4m0 0L7 9m5-5 5 5"/><path d="M5 13v5a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-5"/></svg>`,
 close:`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="m6 6 12 12M18 6 6 18"/></svg>`,
 moon:`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M20.5 15.5A8.5 8.5 0 0 1 8.5 3.5a8.7 8.7 0 1 0 12 12Z"/></svg>`,
 sun:`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.93 4.93l1.41 1.41m11.32 11.32 1.41 1.41M2 12h2m16 0h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"/></svg>`,
 menu:`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 7h16M4 12h16M4 17h16"/></svg>`
};

let selectedFile = null;
let currentResult = null;
let history = JSON.parse(localStorage.getItem("contentlens-history") || "[]");

$("#themeToggle").innerHTML = icons.moon;
$("#removeFile").innerHTML = icons.close;
$("#modalClose").innerHTML = icons.close;
$("#menuToggle").innerHTML = icons.menu;
$("#uploadIcon").innerHTML = icons.upload;
$("#year").textContent = new Date().getFullYear();

function showToast(message, type="info"){
    const el = document.createElement("div");
    el.className = `toast ${type}`;
    el.textContent = message;
    $("#toastStack").appendChild(el);
    setTimeout(()=>el.remove(), 3200);
}
function showError(message){
    $("#errorPanel").textContent = message;
    $("#errorPanel").classList.remove("hidden");
}
function clearError(){ $("#errorPanel").classList.add("hidden"); }

function validateFile(file){
    if(!file) return "Please select a file.";
    const allowed = ["application/pdf","image/png","image/jpeg","image/jpg"];
    const ext = file.name.split(".").pop().toLowerCase();
    if(!["pdf","png","jpg","jpeg"].includes(ext)) return "Unsupported file type. Please upload PDF, PNG, JPG or JPEG.";
    if(file.size === 0) return "The selected file is empty.";
    if(file.size > 10 * 1024 * 1024) return "File size must be 10 MB or less.";
    if(file.type && !allowed.includes(file.type.toLowerCase())) return "The selected file type is not supported.";
    return null;
}

function setFile(file){
    clearError();
    const error = validateFile(file);
    if(error){ selectedFile=null; $("#analyzeBtn").disabled=true; showError(error); return; }
    selectedFile=file;
    $("#dropZone").classList.add("hidden");
    $("#filePreview").classList.remove("hidden");
    $("#fileName").textContent=file.name;
    $("#fileDetails").textContent=`${file.type || "File"} · ${formatBytes(file.size)}`;
    const thumb=$("#fileThumb");
    thumb.innerHTML="";
    if(file.type.startsWith("image/")){
        const img=document.createElement("img");
        img.src=URL.createObjectURL(file);
        thumb.appendChild(img);
    } else thumb.textContent="PDF";
    $("#analyzeBtn").disabled=false;
}

function formatBytes(bytes){
    if(bytes < 1024*1024) return `${(bytes/1024).toFixed(0)} KB`;
    return `${(bytes/(1024*1024)).toFixed(1)} MB`;
}
function resetUpload(){
    selectedFile=null;
    $("#fileInput").value="";
    $("#dropZone").classList.remove("hidden");
    $("#filePreview").classList.add("hidden");
    $("#analyzeBtn").disabled=true;
    $("#dropTitle").textContent="Drop your content here";
    $("#dropSubtitle").textContent="or browse from your computer";
}

$("#chooseFile").addEventListener("click",()=>$("#fileInput").click());
$("#fileInput").addEventListener("change",e=>setFile(e.target.files[0]));
$("#removeFile").addEventListener("click",resetUpload);

["dragenter","dragover"].forEach(evt=>$("#dropZone").addEventListener(evt,e=>{
    e.preventDefault(); $("#dropZone").classList.add("dragging"); $("#dropTitle").textContent="Release to upload";
}));
["dragleave","drop"].forEach(evt=>$("#dropZone").addEventListener(evt,e=>{
    e.preventDefault(); $("#dropZone").classList.remove("dragging");
    if(evt==="dragleave") $("#dropTitle").textContent="Drop your content here";
}));
$("#dropZone").addEventListener("drop",e=>setFile(e.dataTransfer.files[0]));

async function uploadFile(){
    if(!selectedFile) return;
    clearError();
    $("#analyzeBtn").disabled=true;
    $("#loadingPanel").classList.remove("hidden");
    $("#results").classList.add("hidden");
    setStage(1);

    const form=new FormData();
    form.append("file",selectedFile);

    try{
        setStage(1);
        const response=await fetch("/api/analyze",{method:"POST",body:form});
        setStage(2);
        const data=await response.json().catch(()=>({message:"The server returned an invalid response."}));
        if(!response.ok) throw new Error(data.message || "The content could not be analyzed.");
        setStage(3);
        await delay(250);
        currentResult=data;
        renderResults(data);
        saveHistory(data);
        $("#results").classList.remove("hidden");
        $("#results").scrollIntoView({behavior:"smooth",block:"start"});
        showToast("Analysis completed successfully","success");
    }catch(error){
        showError(error.message || "The content could not be analyzed.");
        showToast(error.message || "Analysis failed","error");
    }finally{
        $("#loadingPanel").classList.add("hidden");
        $("#analyzeBtn").disabled=!selectedFile;
    }
}
function setStage(index){
    $$(".stage").forEach((el,i)=>{
        el.classList.toggle("done",i<=index);
        el.classList.toggle("current",i===index);
        el.textContent=(i<=index ? "✓ " : i===index ? "● " : "○ ") + el.textContent.replace(/^[✓●○]\s/,"");
    });
}
function delay(ms){return new Promise(r=>setTimeout(r,ms))}
$("#analyzeBtn").addEventListener("click",uploadFile);

function renderResults(d){
    $("#reportFileName").textContent=d.fileName;
    $("#reportDate").textContent=new Date().toLocaleString();
    $("#qualityValue").textContent=d.contentQuality;
    $("#qualitySummary").textContent=d.contentQuality;
    $("#sentimentSummary").textContent=d.sentiment;
    $("#readingSummary").textContent=d.readingTime;
    animateNumber($("#scoreValue"),d.engagementScore);
    setTimeout(()=>$("#scoreRing").style.background=`conic-gradient(var(--primary) ${d.engagementScore*3.6}deg,var(--border) ${d.engagementScore*3.6}deg)`,50);

    const metrics=[
        ["Words",d.wordCount,"Content length"],["Sentences",d.sentenceCount,"Sentence count"],
        ["Hashtags",d.hashtagCount,"Detected tags"],["Mentions",d.mentionCount,"Detected mentions"],
        ["Links",d.linkCount,"URLs detected"],["Emojis",d.emojiCount,"Unicode emoji"],
        ["Reading",d.readingTime,"At 200 WPM"]
    ];
    $("#metricGrid").innerHTML=metrics.map(x=>`<div class="metric"><span>${x[0]}</span><b>${x[1]}</b><small>${x[2]}</small></div>`).join("");

    const health=[["Engagement",d.engagementScore],["Clarity",d.clarityScore],["Readability",d.readabilityScore]];
    $("#healthBars").innerHTML=health.map(x=>`<div class="progress-row"><div class="progress-label"><span>${x[0]}</span><b>${x[1]}%</b></div><div class="progress-track"><em data-width="${x[1]}%"></em></div></div>`).join("");
    requestAnimationFrame(()=>$$(".progress-track em").forEach(e=>e.style.width=e.dataset.width));

    const tone=d.sentiment;
    $("#sentimentVisual").innerHTML=`<div><div class="sentiment-dot">${tone==="Positive"?"✓":tone==="Negative"?"!":"•"}</div><strong>${tone==="Positive"?"Positive tone":tone==="Negative"?"Needs a more constructive tone":"Balanced tone"}</strong><span>${tone} sentiment detected from the extracted text.</span></div>`;

    $("#textViewer").textContent=d.text;
    $("#textViewer").classList.add("collapsed");
    $("#expandText").textContent="Expand";

    const tags=d.hashtags.length?d.hashtags.map(h=>`<span class="pill">${escapeHtml(h)}</span>`).join(""):"<span class=\"muted\">No hashtags detected.</span>";
    $("#hashtagInsights").innerHTML=`<div class="pill-row">${tags}</div><p class="muted-text">${d.hashtagCount} detected · Suggested range: 2–5</p>`;

    $("#signalGrid").innerHTML=[
        ["Hashtags",d.hashtagCount],["Mentions",d.mentionCount],["Links",d.linkCount],
        ["Emojis",d.emojiCount],["CTA",d.callToActionDetected?"Detected":"Not detected"],["Reading",d.readingTime]
    ].map(x=>`<div class="signal"><span>${x[0]}</span><b>${x[1]}</b></div>`).join("");

    const preview=d.text.length>600?d.text.slice(0,600)+"…":d.text;
    $("#socialPreview").innerHTML=`<div class="social-head"><div class="avatar">CL</div><div><strong>ContentLens Creator</strong><small>Analyzed content</small></div></div><p>${escapeHtml(preview)}</p><div class="social-tags">${d.hashtags.map(escapeHtml).join(" ")}</div><div class="social-actions"><span>Like</span><span>Comment</span><span>Share</span></div>`;

    $("#recommendationList").innerHTML=d.suggestions.map((r,i)=>`<div class="recommendation"><div class="rec-num">${String(i+1).padStart(2,"0")}</div><div><h4>${escapeHtml(r.title)}</h4><p>${escapeHtml(r.description)}</p></div><span class="priority">${escapeHtml(r.priority)}</span></div>`).join("");

    $("#factorList").innerHTML=Object.entries(d.scoreFactors).map(([k,v])=>`<div><div class="factor-head"><span>${escapeHtml(k)}</span><b>${v}%</b></div><div class="factor-track"><em data-width="${v}%"></em></div></div>`).join("");
    requestAnimationFrame(()=>$$(".factor-track em").forEach(e=>e.style.width=e.dataset.width));
}

function animateNumber(el,target){
    const start=performance.now();
    const duration=850;
    function frame(now){
        const p=Math.min(1,(now-start)/duration);
        el.textContent=Math.round(target*(1-Math.pow(1-p,3)));
        if(p<1) requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);
}
function escapeHtml(s){
    return String(s).replace(/[&<>"']/g,m=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#039;"}[m]));
}

function saveHistory(d){
    const item={...d,text:d.text,timestamp:new Date().toISOString()};
    history=[item,...history].slice(0,20);
    localStorage.setItem("contentlens-history",JSON.stringify(history));
    renderHistory();
}
function loadHistoryItem(index){
    currentResult=history[index];
    renderResults(currentResult);
    $("#results").classList.remove("hidden");
    $("#results").scrollIntoView({behavior:"smooth"});
}
function renderHistory(){
    const q=$("#historySearch").value.toLowerCase().trim();
    const sort=$("#historySort").value;
    let items=history.map((x,i)=>({...x,_index:i})).filter(x=>x.fileName.toLowerCase().includes(q));
    items.sort((a,b)=>{
        if(sort==="oldest") return new Date(a.timestamp)-new Date(b.timestamp);
        if(sort==="high") return b.engagementScore-a.engagementScore;
        if(sort==="low") return a.engagementScore-b.engagementScore;
        return new Date(b.timestamp)-new Date(a.timestamp);
    });
    if(!items.length){
        $("#historyList").innerHTML=`<div class="empty-state"><h3>${q?"No matching analysis found.":"No analyses yet"}</h3><p>${q?"Try another filename.":"Upload your first piece of content to start building your insights."}</p>${!q?'<button class="btn primary" onclick="document.querySelector(\'#analyzer\').scrollIntoView({behavior:\'smooth\'})">Analyze Content</button>':""}</div>`;
        return;
    }
    $("#historyList").innerHTML=items.map(x=>`<button class="history-item" data-index="${x._index}"><div><strong>${escapeHtml(x.fileName)}</strong><small class="history-date">${new Date(x.timestamp).toLocaleString()}</small></div><div class="history-score"><b>${x.engagementScore}</b><small>${escapeHtml(x.contentQuality)}</small></div><span>→</span></button>`).join("");
    $$(".history-item").forEach(b=>b.addEventListener("click",()=>loadHistoryItem(Number(b.dataset.index))));
}
$("#historySearch").addEventListener("input",renderHistory);
$("#historySort").addEventListener("change",renderHistory);
renderHistory();

$("#copyText").addEventListener("click",async()=>{
    if(!currentResult)return;
    await navigator.clipboard.writeText(currentResult.text);
    showToast("Copied to clipboard","success");
});
$("#copyRecommendations").addEventListener("click",async()=>{
    if(!currentResult)return;
    const text=currentResult.suggestions.map((x,i)=>`${i+1}. ${x.title}: ${x.description} [${x.priority}]`).join("\n");
    await navigator.clipboard.writeText(text);
    showToast("Copied insights","success");
});
$("#expandText").addEventListener("click",()=>{
    const el=$("#textViewer");
    el.classList.toggle("collapsed");
    $("#expandText").textContent=el.classList.contains("collapsed")?"Expand":"Collapse";
});
$("#newAnalysis").addEventListener("click",()=>{
    $("#results").classList.add("hidden");
    resetUpload();
    window.scrollTo({top:0,behavior:"smooth"});
});
$("#downloadReport").addEventListener("click",()=>window.print());

$("#clearHistory").addEventListener("click",()=>$("#modalBackdrop").classList.remove("hidden"));
$("#modalCancel").addEventListener("click",()=>$("#modalBackdrop").classList.add("hidden"));
$("#modalClose").addEventListener("click",()=>$("#modalBackdrop").classList.add("hidden"));
$("#modalBackdrop").addEventListener("click",e=>{if(e.target===e.currentTarget)e.currentTarget.classList.add("hidden")});
document.addEventListener("keydown",e=>{if(e.key==="Escape")$("#modalBackdrop").classList.add("hidden")});
$("#modalConfirm").addEventListener("click",()=>{
    history=[];localStorage.removeItem("contentlens-history");renderHistory();
    $("#modalBackdrop").classList.add("hidden");showToast("History cleared","success");
});
const theme = document.getElementById("themeToggle");
const thememode = document.getElementById("thememode");

function setTheme(mode) {
    document.documentElement.dataset.theme =
        mode === "dark" ? "dark" : "light";

    localStorage.setItem("contentlens-theme", mode);

    // Update theme icon
    $("#themeToggle").innerHTML =
        mode === "dark" ? icons.sun : icons.moon;

    // Update theme text if the element exists
    if (thememode) {
        thememode.textContent =
            mode === "dark"
                ? "Switch To Light Mode"
                : "Switch To Dark Mode";
    }
}

setTheme(
    localStorage.getItem("contentlens-theme") || "light"
);

$("#themeToggle").addEventListener("click", () => {
    const currentTheme =
        document.documentElement.dataset.theme || "light";

    setTheme(
        currentTheme === "dark"
            ? "light"
            : "dark"
    );
});
$("#menuToggle").addEventListener("click",()=>$("#mobileMenu").classList.toggle("open"));
$$(".mobile-menu a").forEach(a=>a.addEventListener("click",()=>$("#mobileMenu").classList.remove("open")));

window.addEventListener("scroll",()=>$("#siteHeader").classList.toggle("scrolled",window.scrollY>8));
const observer=new IntersectionObserver(entries=>entries.forEach(e=>{if(e.isIntersecting)e.target.classList.add("reveal")}),{threshold:.08});
$$(".panel,.metric,.summary-card,.section-heading").forEach(el=>observer.observe(el));
