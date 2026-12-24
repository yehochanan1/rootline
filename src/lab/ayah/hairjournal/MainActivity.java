package lab.ayah.hairjournal;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
 static final String[] ZONES={"Crown","Hairline","Left temple","Right temple"};
 static final String[] NOTES={
  "One steady check-in is enough for today.",
  "A photo is a record, not a verdict. Keep the conditions consistent and give yourself time.",
  "You don't have to look for change every day. Pick a repeatable routine, then get back to your day.",
  "Pause for a breath. The goal today is a useful comparison, not a perfect picture.",
  "Come back to the same light, the same distance, and the same angle. Let the photos tell their own story."
 };
 static final class Entry {
  final String file, zone, alignment;
  final long time;
  Entry(String f,String z,long t,String a){file=f;zone=z;time=t;alignment=a;}
 }
 static final class Study {
  final String stamp, title, desc, url;
  final String[] supportingSources;
  Study(String s,String t,String d,String u,String... sources){stamp=s;title=t;desc=d;url=u;supportingSources=sources;}
 }
 final List<Study> updated=new ArrayList<>();
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final List<Entry> entries=new ArrayList<>();
 static final Study[] STARTER={
  new Study("DEC 24, 2026  •  EARLY RESEARCH / PHASE 2","GT20029: topical androgen receptor degradation","GT20029 is an investigational topical PROTAC designed to degrade androgen receptors rather than simply block them. A 2025 peer-reviewed randomized, double-blind trial enrolled 180 men with pattern hair loss in China across six groups for 12 weeks. In the 1% twice-weekly study arm, target-area non-vellus hair counts rose 11.94 hairs/cm² from baseline versus 4.57 with matched placebo (a 7.37 hairs/cm² difference; p=0.023). The 0.5% once-daily arm also separated from its matched placebo (16.80 vs 10.10 hairs/cm²; p=0.032); two of four active regimens beat matched placebo. Adverse events were similar across groups and mostly mild during the short study. These are experimental study regimens, not treatment instructions. Kintor planned a Phase IIb/III trial in China for late 2026, but enrollment or dosing had not been independently confirmed as of Dec 24, 2026. Long-term benefit, uncommon adverse effects, and marketing approval for hair loss remain unestablished.","https://pubmed.ncbi.nlm.nih.gov/41328006/","https://doi.org/10.1080/09546634.2025.2574304","https://www.hkexnews.hk/listedco/listconews/sehk/2026/0819/2026081901703.pdf#page=13"),
  new Study("DEC 11, 2026  •  SPONSOR / REGULATORY UPDATE","Pyrilutamide (KX-826): late-stage research","In a 666-person trial in China, Kintor reported about 15 more non-vellus hairs per cm² from baseline at 24 weeks with its 1% formulation versus about 5 with vehicle. These were target-area counts, not proof of hairline restoration. An earlier phase 3 did not show a statistically significant advantage over vehicle. The December manufacturing license is not marketing approval for hair loss.","https://en.kintor.com.cn/news_details/22.html","https://www1.hkexnews.hk/listedco/listconews/sehk/2025/0429/2025042904284.pdf#page=169","https://en.kintor.com.cn/news_details/28.html"),
  new Study("DEC 9, 2026  •  EARLY RESEARCH / LAB","SEMA3C and the hair growth cycle","Researchers found lower SEMA3C expression in affected areas in both pattern hair loss and alopecia areata. Human hair follicles grown in the lab grew longer over six days when given SEMA3C. This did not test scalp regrowth or safety in people.","https://doi.org/10.3389/fmed.2026.2023760"),
  new Study("DEC 7, 2026  •  EARLY RESEARCH / SPONSOR + TRIAL UPDATE","RLS-1496: targeting senescent follicle cells","A 2013 lab study of dermal papilla cells from four men with pattern hair loss and four age-matched controls (ages 20–40) found features of premature cellular senescence. Rubedo is developing a GPX4 modulator intended to target dysfunctional senescent cells. In a second experiment on human follicles outside the body, the sponsor reported 3.4–4.4 times the elongation seen with vehicle, not 3.4–4.4 times more hairs on a scalp. The highest concentration had a numerically better result than finasteride in that lab model, not proof of clinical superiority. On Dec 7 the sponsor announced first dosing in a four-week Phase 2a pilot in men, with initial data expected in the first half of 2027. Clinical hair regrowth, durability and safety remain unproven.","https://www.businesswire.com/news/home/20261207759502/en/","https://pubmed.ncbi.nlm.nih.gov/24244503/","https://clinicaltrials.gov/study/NCT07984119"),
  new Study("NOV 3, 2026  •  EARLY RESEARCH / MICE","An experimental comb treatment outperformed minoxidil in mice","At day 28, fur covered nearly all of the treated patch versus about 70% with topical minoxidil in the same mouse model. The better result came from electrical stimulation combined with two experimental treatments, not the comb alone. Safety and benefit in humans were not tested.","https://www.nature.com/articles/s41467-026-79122-3"),
  new Study("OCT 14, 2026  •  TRIAL UPDATE","PP405 enters a Phase 2/3 trial","The sponsor reported the first participant was dosed in AWAKEN, a trial of topical PP405 in men with pattern hair loss. That is a milestone, not an efficacy result or an approval.","https://clinicaltrials.gov/study/NCT07819435"),
  new Study("SEP 21, 2026  •  RANDOMIZED TRIAL","Oral and topical minoxidil compared","A 100-person trial found no significant difference in photo-rated improvement after 24 weeks. It was not designed to establish equivalence. Unwanted hair was reported more often with oral treatment.","https://pubmed.ncbi.nlm.nih.gov/43047224/"),
  new Study("APR 15, 2026  •  SPONSOR REPORT","Clascoterone at 12 months","The sponsor reported continued gains among selected responders who stayed on treatment. This is follow-up in a selected group. Cosmo said it planned a U.S. filing for early 2027, not approval or a launch. The acne cream is a different product.","https://www.cosmohealthconfidence.com/news/98958067-clascoterone-12-month-safety-results-ende"),
  new Study("2025  •  EARLY RESEARCH / CASE–CONTROL","An inflammation-related marker in pattern hair loss","A clinic study found higher average blood levels of NF-κB in 30 men with pattern hair loss than in 30 age-matched controls (7.89 vs. 3.04 ng/mL). The study measured blood levels, not immune activity in the scalp. It cannot show what caused the difference or whether lowering the marker would help hair grow. It did not test gut permeability or thymus function.","https://doi.org/10.4103/abmj.abmj_13_25"),
  new Study("2014–2025  •  EARLY RESEARCH / MICE + SMALL HUMAN TRIAL","Peppermint oil: promising in mice, unproven for pattern hair loss","In a 2014 experiment on shaved mice, 3% peppermint oil produced about 92% visual regrowth at four weeks versus 55% with 3% minoxidil, using a photographic scoring scale (five mice per group in the regrowth comparison). These percentages were not increases in follicle count. A 2025 one-month randomized study of 60 young women with diffuse shedding found no significant hair-count advantage for peppermint plus coconut oil over coconut oil alone. Neither study establishes that peppermint oil treats male pattern hair loss. Peppermint oil can irritate skin; tingling does not establish hair growth.","https://pmc.ncbi.nlm.nih.gov/articles/PMC4289931/","https://www.mansapublishers.com/ijim/article/view/4875","https://www.nccih.nih.gov/health/peppermint-oil"),
  new Study("JUN 2024  •  EARLY RESEARCH / LAB","Butyrate and the scalp follicle microbiome","Lousada and colleagues found that butyrate, a metabolite produced by some bacteria living in hair follicles, delayed entry into the regression phase in cultured human scalp follicles and increased markers of cellular recycling, mitochondrial activity and antimicrobial defenses. The follicles were treated outside the body; this was not a clinical trial of oral or topical sodium butyrate, and it does not establish hair regrowth or treatment of male pattern hair loss.","https://doi.org/10.1016/j.jid.2023.11.006"),
  new Study("2019  •  BASIC RESEARCH / MICE","How lymphatic vessels interact with hair follicles","In mouse skin, small lymphatic vessels connect the regions containing hair follicle stem cells and change shape during the growth cycle. Experiments found that removing these vessels interfered with growth. These studies do not establish that poor scalp lymph drainage causes human pattern hair loss or that massage or drainage treatments reverse it.","https://pubmed.ncbi.nlm.nih.gov/31475747/","https://pubmed.ncbi.nlm.nih.gov/31672914/","https://pubmed.ncbi.nlm.nih.gov/31344105/"),
  new Study("MAY 2013  •  OBSERVATIONAL TWIN STUDY","Identical twins can thin differently","In a study of 46 pairs of identical male twins, longer smoking history was linked to more thinning at the front and crown. Longer self-reported stress was linked to more crown thinning. The study compared photos and questionnaires. It did not measure epigenetic changes or show that reducing stress or quitting smoking restores hair.","https://pubmed.ncbi.nlm.nih.gov/23629119/"),
  new Study("TRIAL ARCHIVE  •  RESULTS NOT POSTED","RU58841: a trial registration is not a result","A completed human study is registered under PSK 3841, but the registry does not provide results. Published work on human scalp grafts was done in mice. This does not establish benefit or long-term safety in people. RU58841 is not an approved hair-loss treatment.","https://www.isrctn.com/ISRCTN71083772")
 };
 private android.content.SharedPreferences prefs;
 private LinearLayout root, body;
 private MediaPlayer player;
 private AudioManager soundManager;
 private final AudioManager.OnAudioFocusChangeListener focus=event->{if(event==AudioManager.AUDIOFOCUS_LOSS || event==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)stopAudio();else if(event==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK && player!=null)player.setVolume(.09f,.09f);else if(event==AudioManager.AUDIOFOCUS_GAIN && player!=null)player.setVolume(.28f,.28f);};
 private int tab=0;
 private String zone=ZONES[0];
 private boolean dark,fetching=false;
 private String feedStatus="";
 private int BG,SURFACE,TEXT,MUTED,ACCENT,ONACCENT,PALE,LINE;
 private TextView sound;
 private boolean disposed=false;

 @Override public void onCreate(Bundle restore) {
  super.onCreate(restore);
  prefs=getSharedPreferences("rootline",MODE_PRIVATE);
  if(restore!=null){tab=restore.getInt("tab");zone=restore.getString("zone","Crown");}
  loadEntries(); show();
 }
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("tab",tab);b.putString("zone",zone);}
 @Override protected void onStart(){super.onStart();if(prefs!=null && prefs.getBoolean("music",false)) play();}
 @Override protected void onStop(){stopAudio();super.onStop();}
 @Override protected void onDestroy(){disposed=true;stopAudio();worker.shutdownNow();super.onDestroy();}
 private AlertDialog.Builder alert(){return new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);}
 private void palette(){
  int sys=getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK;
  String setting=prefs.getString("theme","System");
  dark=setting.equals("Dark")||(setting.equals("System")&&sys==Configuration.UI_MODE_NIGHT_YES);
  BG=Color.parseColor(dark?"#101E18":"#ECF3EB");
  SURFACE=Color.parseColor(dark?"#1A2D24":"#F9FCF7");
  TEXT=Color.parseColor(dark?"#EDF5EA":"#173527");
  MUTED=Color.parseColor(dark?"#B6C9BB":"#4E6A58");
  ACCENT=Color.parseColor(dark?"#BEE2BA":"#315C45");
  ONACCENT=Color.parseColor(dark?"#193427":"#FFFFFF");
  PALE=Color.parseColor(dark?"#274236":"#DDEADC");
  LINE=Color.parseColor(dark?"#375143":"#CCDCCD");
 }
 private int px(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private GradientDrawable fill(int c,float radius,int border){
  GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(px(radius));if(border!=0)d.setStroke(px(1),border);return d;
 }
 private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
 private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
 private TextView txt(String s,float size,int color,boolean bold){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setIncludeFontPadding(true);
  if(bold)v.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));v.setLineSpacing(px(2),1.04f);return v;
 }
 private void space(LinearLayout l,int h){l.addView(new View(this),lp(-1,px(h)));}
 private void label(LinearLayout l,String s){TextView v=txt(s,11,MUTED,true);v.setLetterSpacing(.15f);l.addView(v);}
 private void title(LinearLayout l,String s){TextView v=txt(s,35,TEXT,false);v.setTypeface(Typeface.create("serif",Typeface.NORMAL));l.addView(v);}
 private void paragraph(LinearLayout l,String s){l.addView(txt(s,14,MUTED,false));}
 private TextView action(String name,Runnable fn,boolean primary){
  TextView t=txt(name,14,primary?ONACCENT:TEXT,true);t.setGravity(Gravity.CENTER);t.setMinHeight(px(48));t.setPadding(px(13),px(9),px(13),px(9));t.setBackground(fill(primary?ACCENT:PALE,14,0));t.setOnClickListener(v->fn.run());t.setFocusable(true);return t;
 }
 private LinearLayout card(LinearLayout parent){
  LinearLayout l=col();l.setPadding(px(17),px(15),px(17),px(15));l.setBackground(fill(SURFACE,21,LINE));LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=px(12);parent.addView(l,p);return l;
 }
 private void show(){
  palette();
  getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
  root=col();root.setBackgroundColor(BG);
  root.setOnApplyWindowInsetsListener((v,in)->{
    if(Build.VERSION.SDK_INT>=35){android.graphics.Insets q=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(q.left,q.top,q.right,q.bottom);}
    return in;
  });
  setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(px(18),px(5),px(18),px(5));root.addView(header,lp(-1,px(57)));
  ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.rootline);icon.setContentDescription(null);icon.setBackground(fill(PALE,11,0));icon.setClipToOutline(true);header.addView(icon,lp(px(33),px(33)));
  TextView brand=txt("  Rootline",23,TEXT,true);brand.setTypeface(Typeface.create("serif",Typeface.BOLD));header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  sound=action(prefs.getBoolean("music",false)?"Sound on":"Sound off",()->{
   boolean on=!prefs.getBoolean("music",false);prefs.edit().putBoolean("music",on).apply();
   if(on)play();else stopAudio();
   sound.setText(on?"Sound on":"Sound off");
  },false);header.addView(sound,lp(-2,px(43)));
  TextView opts=action("⋯",this::settings,false);opts.setContentDescription("Settings");LinearLayout.LayoutParams op=lp(px(46),px(43));op.leftMargin=px(6);header.addView(opts,op);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  body=col();body.setPadding(px(19),px(8),px(19),px(16));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
  switch(tab){case 1:photos();break;case 2:feed();break;case 3:guide();break;default:today();}
  LinearLayout nav=row();nav.setPadding(px(11),px(5),px(11),px(8));nav.setGravity(Gravity.CENTER);nav.setBackgroundColor(BG);
  String[] n={"Today","Photos","Research","Guide"};String[] sy={"◉","▣","≋","◇"};
  for(int j=0;j<n.length;j++){
   final int k=j;
   TextView b=txt(sy[j]+"\n"+n[j],13,j==tab?ACCENT:MUTED,true);b.setGravity(Gravity.CENTER);b.setContentDescription(n[j]+(j==tab?", selected":""));
   b.setBackground(fill(j==tab?PALE:BG,14,0));b.setFocusable(true);b.setOnClickListener(v->{tab=k;show();});
   LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,px(50),1);np.leftMargin=px(2);np.rightMargin=px(2);nav.addView(b,np);
  }
  root.addView(nav,lp(-1,-2));
 }
 private void today(){
  label(body,"YOUR PRIVATE SCALP JOURNAL"); title(body,"Make it steady."); space(body,3);
  paragraph(body,"Repeatable photos and a calmer routine for men tracking changes over time.");
  space(body,15);
  LinearLayout hero=card(body);hero.setBackground(fill(PALE,23,0));
  LinearLayout headline=row();headline.setGravity(Gravity.CENTER_VERTICAL);hero.addView(headline,lp(-1,-2));
  LinearLayout words=col();headline.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  label(words,"TODAY'S CHECK-IN");space(words,4);words.addView(txt("Same angle.\nBetter comparisons.",23,TEXT,true));
  View motif=new Rings(this);headline.addView(motif,lp(px(84),px(92)));
  paragraph(hero,entries.isEmpty()?"Start with a baseline. No account or upload needed.":entries.size()+" private "+(entries.size()==1?"photo":"photos")+" saved on this device.");
  space(hero,12);hero.addView(action("Take a scalp photo",()->{tab=1;chooseZone();},true),lp(-1,-2));
  LinearLayout steady=card(body);label(steady,"A MOMENT TO RESET");space(steady,5);
  int day=(int)(System.currentTimeMillis()/86400000L);steady.addView(txt(NOTES[Math.floorMod(day,NOTES.length)],17,TEXT,false));
  space(steady,11);steady.addView(action("Open a breathing pause",this::breathe,false));
  paragraph(body,"Private by default. Photos stay inside Rootline unless you share screenshots yourself.");
 }
 private void chooseZone(){
  alert().setTitle("Which area?").setItems(ZONES,(d,k)->{
   zone=ZONES[k];tab=1; show();
   Intent i=new Intent(this,ScalpCameraActivity.class).putExtra("zone",zone);startActivityForResult(i,42);
  }).setNegativeButton("Cancel",null).show();
 }
 private void photos(){
  label(body,"PRIVATE PROGRESS");title(body,"Scalp photos");space(body,3);
  paragraph(body,"Use the same camera, lighting, hair condition and distance. Guides compare phone tilt, not hair density or head position.");
  space(body,12);
  LinearLayout p=card(body);label(p,"COMPARE THIS AREA");space(p,7);
  Spinner drop=new Spinner(this);ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,ZONES);drop.setAdapter(ad);drop.setMinimumHeight(px(46));drop.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));p.addView(drop);drop.setSelection(Arrays.asList(ZONES).indexOf(zone));
  drop.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> v){} public void onItemSelected(AdapterView<?> v,View item,int idx,long id){if(item instanceof TextView)((TextView)item).setTextColor(TEXT);if(!zone.equals(ZONES[idx])){zone=ZONES[idx];show();}}});
  List<Entry> match=new ArrayList<>();for(Entry e:entries)if(e.zone.equals(zone))match.add(e);
  if(match.isEmpty()){
   space(p,8);paragraph(p,"No photos in this area yet. The first photo becomes your visual baseline.");
  }else{
   LinearLayout lr=row();lr.setBaselineAligned(false);p.addView(lr,lp(-1,-2));
   if(match.size()>1){photoTile(lr,match.get(match.size()-1),"Baseline");photoTile(lr,match.get(0),"Latest");}
   else photoTile(lr,match.get(0),"Baseline");
   space(p,8);paragraph(p,match.get(0).alignment.isEmpty()?"Compare photos taken under similar conditions.":match.get(0).alignment);
  }
  space(p,10);p.addView(action("Take photo • "+zone,()->{startActivityForResult(new Intent(this,ScalpCameraActivity.class).putExtra("zone",zone),42);},true));
  if(!match.isEmpty()){
   LinearLayout hist=card(body);label(hist,"RECENT CHECK-INS");space(hist,5);
   for(int j=0;j<Math.min(8,match.size());j++){
    Entry en=match.get(j);LinearLayout rr=row();rr.setGravity(Gravity.CENTER_VERTICAL);
    TextView date=txt(date(en.time),14,TEXT,false);rr.addView(date,new LinearLayout.LayoutParams(0,-2,1));rr.addView(action("View",()->viewPhoto(en),false),lp(px(67),px(43)));hist.addView(rr);space(hist,4);
   }
  }
 }
 private void photoTile(LinearLayout parent,Entry e,String name){
  LinearLayout c=col();LinearLayout.LayoutParams w=new LinearLayout.LayoutParams(0,-2,1);w.setMargins(px(3),px(5),px(3),0);parent.addView(c,w);
  label(c,name.toUpperCase(Locale.US));
  ImageView img=new ImageView(this);img.setBackground(fill(PALE,13,0));img.setClipToOutline(true);img.setScaleType(ImageView.ScaleType.FIT_CENTER);img.setContentDescription(name+" scalp photo");img.setImageBitmap(bitmap(e,600));c.addView(img,lp(-1,px(160)));img.setOnClickListener(v->viewPhoto(e));
  c.addView(txt(date(e.time),12,MUTED,false));
 }
 private Bitmap bitmap(Entry e,int max){
  File f=new File(new File(getFilesDir(),"scalp_photos"),e.file);
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getAbsolutePath(),o);
  o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max*2)o.inSampleSize*=2;
  o.inJustDecodeBounds=false;return BitmapFactory.decodeFile(f.getAbsolutePath(),o);
 }
 private void viewPhoto(Entry e){
  ImageView v=new ImageView(this);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setImageBitmap(bitmap(e,1400));v.setAdjustViewBounds(true);v.setMaxHeight(px(450));
  alert().setTitle(e.zone+" • "+date(e.time)).setView(v).setPositiveButton("Close",null).setNeutralButton("Delete",(di,k)->{
    alert().setTitle("Delete this photo?").setMessage("This removes the local photo and its date from the journal.").setNegativeButton("Keep",null).setPositiveButton("Delete",(dd,kk)->{
      File f=new File(new File(getFilesDir(),"scalp_photos"),e.file);
      if(f.exists()&&!f.delete()){Toast.makeText(this,"Could not remove the photo.",Toast.LENGTH_SHORT).show();return;}
      entries.remove(e);saveEntries();show();
    }).show();
  }).show();
 }
 private void feed(){
  label(body,"THE EVIDENCE FEED");title(body,"What’s new");space(body,3);
  paragraph(body,"Sources first. Separate study results from trial milestones and sponsor reports.");
  space(body,11);
  body.addView(action(fetching?"Loading PubMed…":"Check for recent PubMed papers",()->{if(!fetching)refresh();},true),lp(-1,-2));
  space(body,6);paragraph(body,feedStatus.isEmpty()?"On demand only. Rootline sends a topic search, never your photos or check-ins.":feedStatus);space(body,12);
  if(!updated.isEmpty()){label(body,"RECENT PUBMED RESULTS • NOT EDITORIALLY REVIEWED");space(body,6);for(Study s:updated)study(s);}
  label(body,"CURATED RESEARCH");space(body,6);for(Study s:STARTER)study(s);
 }
 private void study(Study s){LinearLayout c=card(body);label(c,s.stamp);space(c,7);c.addView(txt(s.title,19,TEXT,true));space(c,5);paragraph(c,s.desc);space(c,9);c.addView(action("Read source ↗",()->open(s.url),false));for(int i=0;i<s.supportingSources.length;i++){final String link=s.supportingSources[i];c.addView(action("Supporting source "+(i+1)+" ↗",()->open(link),false));}}
 private void refresh(){
  fetching=true;feedStatus="Searching for newly published research…";show();
  worker.execute(()->{
   List<Study> fresh=new ArrayList<>();String msg;
   try{
    String term=URLEncoder.encode("(androgenetic alopecia[Title/Abstract] OR male pattern hair loss[Title/Abstract]) AND (clinical trial[Publication Type] OR randomized[Title/Abstract])","UTF-8");
    String api="https://eutils.ncbi.nlm.nih.gov/entrez/eutils/";
    JSONArray ids=request(api+"esearch.fcgi?db=pubmed&retmode=json&retmax=8&sort=pub_date&reldate=365&datetype=pdat&term="+term).getJSONObject("esearchresult").getJSONArray("idlist");
    StringBuilder in=new StringBuilder();
    for(int j=0;j<ids.length();j++){String s=ids.getString(j);if(s.matches("[0-9]{1,12}")){if(in.length()>0)in.append(',');in.append(s);}}
    if(in.length()>0){
     JSONObject out=request(api+"esummary.fcgi?db=pubmed&retmode=json&id="+in).getJSONObject("result");
     JSONArray ui=out.getJSONArray("uids");
     for(int k=0;k<ui.length();k++){
      String id=ui.getString(k);if(!id.matches("[0-9]{1,12}"))continue;
      JSONObject o=out.optJSONObject(id);if(o==null)continue;
      String ti=o.optString("title").trim();if(ti.isEmpty())continue;
      fresh.add(new Study(o.optString("pubdate","RECENT")+"  •  PUBMED",ti,o.optString("fulljournalname","Read the study details and limitations."),"https://pubmed.ncbi.nlm.nih.gov/"+id+"/"));
     }
    }
    msg=fresh.isEmpty()?"No matching papers came back. The curated cards are still available.":"Updated just now from PubMed. These are search results, not treatment recommendations.";
   }catch(Exception ex){msg="PubMed couldn’t be reached. The curated cards are still available.";}
   String state=msg;runOnUiThread(()->{if(disposed)return;fetching=false;feedStatus=state;if(!fresh.isEmpty()){updated.clear();updated.addAll(fresh);}if(tab==2)show();});
  });
 }
 private JSONObject request(String path) throws Exception{
  HttpsURLConnectionSafe h=new HttpsURLConnectionSafe(path);return h.json();
 }
 private static final class HttpsURLConnectionSafe{
  final String url; HttpsURLConnectionSafe(String u){url=u;}
  JSONObject json()throws Exception{
   javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)new URL(url).openConnection();
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(8500);c.setReadTimeout(9000);c.setRequestProperty("Accept","application/json");
   try{if(c.getResponseCode()!=200)throw new IOException("HTTP");try(InputStream i=c.getInputStream()){
     ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=i.read(b))!=-1){if(o.size()+n>1000000)throw new IOException("Response too large");o.write(b,0,n);}
     return new JSONObject(new String(o.toByteArray(),StandardCharsets.UTF_8));
   }}finally{c.disconnect();}
  }
 }
 private void guide(){
  label(body,"U.S. MEDICATION GUIDE");title(body,"Treatment guide");space(body,4);
  paragraph(body,"For education, not diagnosis or a treatment plan. Check the product label and discuss prescription options with a clinician.");
  space(body,13);
  LinearLayout evidence=card(body);label(evidence,"U.S. EVIDENCE AT A GLANCE");space(evidence,6);
  evidence.addView(txt("Established options and what they can show",20,TEXT,true));space(evidence,4);
  paragraph(evidence,"Topical minoxidil and prescription finasteride have controlled human trial evidence for male pattern hair loss. Minoxidil is not an androgen blocker; finasteride reduces DHT. A study showing more hairs in a measured scalp area is not proof of a restored hairline.");
  space(evidence,6);
  paragraph(evidence,"Men’s 5% topical minoxidil labels do not cover frontal baldness or a receding hairline. Finasteride’s U.S. label says effectiveness at receding temples has not been established. See Research for drugs still being studied.");
  space(evidence,7);
  evidence.addView(action("Read the minoxidil label ↗",()->open("https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=c4326bb4-aa09-4bed-946e-df84d7c7ae48"),false));
  evidence.addView(action("Read the finasteride label ↗",()->open("https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=6f904709-65aa-44ce-b144-b4c8a0416e36"),false));
  guideCard("LIQUID  •  OTC","5% topical solution","Often the less expensive option, especially in generic multipacks; prices vary. The example label contains alcohol and propylene glycol. Check the label if either ingredient has irritated your scalp.","Read solution Drug Facts","https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=c4326bb4-aa09-4bed-946e-df84d7c7ae48");
  guideCard("FOAM  •  OTC","5% topical foam","The example foam does not list propylene glycol, but contains alcohol and other ingredients. Foam can cost more per labeled month. Compare the specific labels and package sizes.","Read foam Drug Facts","https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=d3260777-d56a-4a35-ac82-b0e8e8021517");
  LinearLayout shedding=card(body);label(shedding,"STARTING TOPICAL MINOXIDIL");space(shedding,6);
  shedding.addView(txt("What if I shed more at first?",20,TEXT,true));space(shedding,4);
  paragraph(shedding,"The U.S. leaflet for men’s 5% solution says shedding may briefly increase. If the extra shedding continues after two weeks, it advises seeing a doctor. The leaflet says some men may need four months to see results.");
  space(shedding,6);
  paragraph(shedding,"In a small 2025 study, people counted more shed hairs at week four than before starting. A separate study enrolled 142 people at three Chinese hospitals to track shedding using wash counts. Neither study had an untreated comparison group. Their timelines cannot predict yours, and shedding is not proof of regrowth.");
  space(shedding,8);
  shedding.addView(action("Read U.S. leaflet ↗",()->open("https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=c4326bb4-aa09-4bed-946e-df84d7c7ae48"),false));
  shedding.addView(action("Read 49-person study ↗",()->open("https://doi.org/10.1080/09546634.2025.2480739"),false));
  shedding.addView(action("Read three-hospital study ↗",()->open("https://pubmed.ncbi.nlm.nih.gov/40835129/"),false));
  guideCard("TABLET  •  PRESCRIPTION","Oral is different","Oral minoxidil is prescription-only. Its U.S. approval is for certain cases of high blood pressure, not hair loss; use for hair loss is off-label. Ask a clinician rather than swapping one form for the other.","Read AAD guidance","https://www.aad.org/public/diseases/hair-loss/treatment/male-pattern-hair-loss-treatment");
  label(body,"PRESCRIPTION  •  FINASTERIDE");space(body,6);
  guideCard("ORAL FINASTERIDE 1 MG","What five years of treatment showed","Average hair counts peaked in the first two years, then declined slowly but stayed above baseline through year five with continued use. At year five, 35% on finasteride and 100% on placebo had fewer hairs than at baseline. Only 15 placebo participants had five-year hair counts. A separate photo assessment rated 90% on finasteride and 25% on placebo as stable or improved at year five. Photo ratings and hair counts measure different things.","Read U.S. Propecia label","https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=6f904709-65aa-44ce-b144-b4c8a0416e36");
  guideCard("U.S. LABEL","Sexual side effects","In year one, 3.8% on finasteride and 2.1% on placebo reported at least one of three effects (a difference of 1.7 percentage points): lower sex drive, erection problems or ejaculation problems. Each was reported in 0.3% or less by year five. Sexual symptoms continuing after stopping have also been reported; their frequency is unknown.","Read U.S. Propecia label","https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=6f904709-65aa-44ce-b144-b4c8a0416e36");
  LinearLayout longTerm=card(body);label(longTerm,"2026  •  RANDOMIZED TRIAL FOLLOW-UP");space(longTerm,6);
  longTerm.addView(txt("Long-term finasteride safety: what was measured",20,TEXT,true));space(longTerm,4);
  paragraph(longTerm,"A follow-up of the Prostate Cancer Prevention Trial linked 14,239 men aged 55 or older at enrollment to Medicare claims. They had been randomized to 5 mg finasteride or placebo for up to seven years. Across a median 20 years of follow-up, erectile dysfunction was recorded in 21.8% of the finasteride group and 21.7% of the placebo group; no increase was statistically significant among 22 prespecified conditions at the study's 1% significance threshold.");
  space(longTerm,6);
  paragraph(longTerm,"The original trial found more sexual symptoms during treatment on finasteride. The later claims analysis cannot capture every unreported symptom, confirm individual persistence after stopping, or establish the risk for younger men taking 1 mg for hair. A 2016 analysis of the same trial also found a modest increase in new depression claims (HR 1.10, 95% CI 1.01–1.19). Persistent sexual symptoms remain listed in the U.S. label. Discuss new symptoms with your prescriber.");
  space(longTerm,8);
  longTerm.addView(action("Read 2026 trial follow-up ↗",()->open("https://pmc.ncbi.nlm.nih.gov/articles/PMC13625805/"),false));
  longTerm.addView(action("Read 2016 depression analysis ↗",()->open("https://pubmed.ncbi.nlm.nih.gov/27565902/"),false));
  guideCard("EMA SAFETY REVIEW","Mood changes and suicidal thoughts","The EMA confirmed suicidal thoughts as a side effect of finasteride tablets, with unknown frequency. Its advice for anyone taking 1 mg tablets for hair loss: if your mood changes, stop taking them and contact your doctor promptly.","Read EMA safety advice","https://www.ema.europa.eu/en/medicines/human/referrals/finasteride-dutasteride-containing-medicinal-products");
  guideCard("2024  •  OBSERVATIONAL STUDY","Depression in medical records","An Israeli study recorded depression within two years in 0.5% of men prescribed 1 mg finasteride for pattern hair loss and 0.4% of matched controls. The controls did not have diagnosed pattern hair loss, so the study cannot isolate the effect of the drug.","Read the study","https://pubmed.ncbi.nlm.nih.gov/39138902/");
  guideCard("RELATED PRESCRIPTION DRUG","Dutasteride has a different U.S. indication","Dutasteride also reduces DHT. Its U.S. approval is for an enlarged prostate, so use for pattern hair loss is off-label in the U.S. The label lists erection problems, lower sex drive, and ejaculation problems. It notes these may persist after stopping and that dutasteride’s role in persistence is unknown.","Read U.S. Avodart label","https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=960797b3-09b1-4d6a-8ece-8b5d918e93e4");
  guideCard("PRESCRIPTION SAFETY","Before starting a hair-loss pill","Talk with a licensed clinician about the cause of your hair loss, potential side effects, and how to follow up. Telehealth can be an option; a checkout that offers prescription pills without a prescription is a red flag. Use a state-licensed pharmacy. If you develop new sexual symptoms while taking a hair-loss pill, tell your prescriber what you take and when the symptoms started.","Read FDA online pharmacy guidance","https://www.fda.gov/consumers/consumer-updates/how-buy-medicines-safely-online-pharmacy");
  label(body,"HAIR CARE  •  NOT A REGROWTH TREATMENT");space(body,6);
  LinearLayout coconut=card(body);label(coconut,"HAIR SHAFT EVIDENCE");space(coconut,6);
  coconut.addView(txt("Coconut oil: less fibre damage, not proven regrowth",20,TEXT,true));space(coconut,4);
  paragraph(coconut,"A 2003 industry-lab study compared coconut, sunflower and mineral oil. Coconut oil reduced protein loss from damaged and undamaged hair when used before or after washing. That is a hair-shaft conditioning result, not evidence that follicles grow new hair.");
  space(coconut,6);
  paragraph(coconut,"A 2022 systematic review of 22 articles on coconut, castor and argan oils found evidence for coconut oil in brittle hair, but limited evidence for hair growth. Do not substitute an oil for a proven treatment for male pattern hair loss.");
  space(coconut,8);
  coconut.addView(action("Read 2003 fibre study ↗",()->open("https://pubmed.ncbi.nlm.nih.gov/12715094/"),false));
  coconut.addView(action("Read 2022 review ↗",()->open("https://pubmed.ncbi.nlm.nih.gov/35816075/"),false));
  LinearLayout safe=card(body);label(safe,"WHEN TO GET HELP");space(safe,6);
  paragraph(safe,"Ask a clinician about sudden, patchy, or unexplained hair loss, or if your scalp is irritated. If you have heart disease, ask before use. Read your product’s warnings and keep it away from children and pets.");
  space(safe,10);paragraph(safe,"Prototype has no ads, retail referral links, tracking SDKs or accounts.");
 }
 private void guideCard(String k,String title,String b,String l,String u){LinearLayout c=card(body);label(c,k);space(c,6);c.addView(txt(title,20,TEXT,true));space(c,4);paragraph(c,b);space(c,10);c.addView(action(l+" ↗",()->open(u),false));}
 private void open(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(ActivityNotFoundException e){alert().setTitle("Open this source on another device").setMessage(u).setPositiveButton("Close",null).show();}}
 private void settings(){
  String[] items={"Theme","Privacy","Delete all photos"};
  alert().setTitle("Rootline settings").setItems(items,(d,k)->{
   if(k==0){String[] a={"System","Light","Dark"};alert().setTitle("Theme").setSingleChoiceItems(a,Arrays.asList(a).indexOf(prefs.getString("theme","System")),(v,pos)->{prefs.edit().putString("theme",a[pos]).apply();v.dismiss();show();}).setNegativeButton("Cancel",null).show();}
   else if(k==1){alert().setTitle("Private by default").setMessage("Photos and dates are stored in the app’s private storage. No account, photo upload, app analytics, or cloud backup is enabled. Research refresh sends a topic-only request to PubMed. Source links open in your browser.").setPositiveButton("Done",null).show();}
   else alert().setTitle("Delete all scalp photos?").setMessage("This removes the photos and resets the angle baselines. It can’t be undone.").setNegativeButton("Keep them",null).setPositiveButton("Delete photos",(q,j)->deleteAll()).show();
  }).show();
 }
 private void deleteAll(){
  File dir=new File(getFilesDir(),"scalp_photos");File[] files=dir.listFiles();boolean ok=true;if(files!=null)for(File f:files)if(f.isFile()&&!f.delete())ok=false;
  loadEntries(); if(ok){getSharedPreferences("scalp_tilt_baselines",MODE_PRIVATE).edit().clear().apply();}
  if(!ok)Toast.makeText(this,"Some files could not be removed.",Toast.LENGTH_SHORT).show();
  saveEntries();show();
 }
 private void breathe(){
  LinearLayout box=col();box.setPadding(px(20),px(7),px(20),px(13));TextView phase=txt("Take a comfortable breath",22,TEXT,true);
  phase.setGravity(Gravity.CENTER);box.addView(phase,lp(-1,px(75)));paragraph(box,"No timer to beat. Breathe comfortably and stop whenever you like.");
  AlertDialog dialog=alert().setTitle("A quiet pause").setView(box).setPositiveButton("Done",null).create();
  final Handler h=new Handler(Looper.getMainLooper());
  final Runnable ticker=new Runnable(){int i=0;public void run(){if(!dialog.isShowing())return;phase.setText((i++%2==0)?"Breathe in gently":"Let the breath out");h.postDelayed(this,4200);}};
  dialog.setOnDismissListener(v->h.removeCallbacks(ticker));dialog.show();h.post(ticker);
 }
 private void play(){
  if(player!=null)return;
  try{soundManager=(AudioManager)getSystemService(AUDIO_SERVICE);if(soundManager==null || soundManager.requestAudioFocus(focus,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return;player=MediaPlayer.create(this,R.raw.calm);if(player!=null){player.setLooping(true);player.setVolume(.28f,.28f);player.start();}}
  catch(RuntimeException e){stopAudio();}
 }
 private void stopAudio(){if(player!=null){try{player.release();}catch(RuntimeException ignored){}player=null;}if(soundManager!=null){soundManager.abandonAudioFocus(focus);soundManager=null;}}
 private void loadEntries(){
  entries.clear();Set<String> added=new HashSet<>();File dir=new File(getFilesDir(),"scalp_photos");
  try{JSONArray j=new JSONArray(prefs.getString("entries","[]"));for(int n=0;n<j.length();n++){
   JSONObject o=j.getJSONObject(n);String f=o.getString("file");if(f.matches("[a-zA-Z0-9_-]+\\.jpg")&&new File(dir,f).isFile()&&added.add(f))entries.add(new Entry(f,o.getString("zone"),o.getLong("time"),o.optString("alignment")));
  }}catch(JSONException ignored){}
  File[] fs=dir.listFiles();if(fs!=null)for(File f:fs){
   String n=f.getName();if(n.matches("[a-zA-Z0-9_-]+\\.jpg")&&f.isFile()&&f.length()>0&&added.add(n)){
    String z="Crown";for(String option:ZONES)if(n.startsWith(option.toLowerCase(Locale.US).replace(' ','-')+"_"))z=option;
    entries.add(new Entry(n,z,f.lastModified(),""));
   }
  }
  entries.sort((a,b)->Long.compare(b.time,a.time));
 }
 private void saveEntries(){
  JSONArray j=new JSONArray();for(Entry e:entries)try{j.put(new JSONObject().put("file",e.file).put("zone",e.zone).put("time",e.time).put("alignment",e.alignment));}catch(JSONException ignored){}
  prefs.edit().putString("entries",j.toString()).apply();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=42||result!=RESULT_OK||data==null)return;
  String path=data.getStringExtra("photo_path");if(path==null)return;
  File f=new File(path),dir=new File(getFilesDir(),"scalp_photos");if(!dir.equals(f.getParentFile())||!f.isFile())return;
  String z=data.getStringExtra("zone");if(Arrays.asList(ZONES).contains(z))zone=z;
  String a=data.getStringExtra("alignment_status");for (Iterator<Entry> iter=entries.iterator();iter.hasNext();) {if(iter.next().file.equals(f.getName()))iter.remove();}
  entries.add(0,new Entry(f.getName(),zone,data.getLongExtra("photo_time",System.currentTimeMillis()),a==null?"":a));
  saveEntries();tab=1;show();Toast.makeText(this,"Photo saved on this device.",Toast.LENGTH_SHORT).show();
 }
 private String date(long t){return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(t));}
 private class Rings extends View{
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);Rings(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  protected void onDraw(Canvas canvas){
   float x=getWidth()*.52f,y=getHeight()*.54f,w=getWidth();
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(px(1.05f));paint.setColor(dark?0xff679b82:0xff81a78d);
   for(int i=0;i<4;i++)canvas.drawOval(x-w*(.23f+i*.062f),y-w*(.22f+i*.06f),x+w*(.23f+i*.062f),y+w*(.22f+i*.06f),paint);
   paint.setStrokeWidth(px(2.2f));paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(ACCENT);
   Path p=new Path();p.moveTo(x-w*.19f,y+w*.19f);p.cubicTo(x-w*.04f,y+w*.08f,x+w*.04f,y-w*.18f,x+w*.18f,y-w*.22f);p.cubicTo(x+w*.20f,y-w*.02f,x+w*.08f,y+w*.13f,x-w*.10f,y+w*.10f);canvas.drawPath(p,paint);
  }
 }
}
