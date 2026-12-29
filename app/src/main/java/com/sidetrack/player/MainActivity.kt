package com.sidetrack.player
import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.graphics.Color
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
class MainActivity:Activity(){
 data class Song(val id:Long,val title:String,val uri:Uri)
 var songs=listOf<Song>(); var shown=listOf<Song>(); var current=-1; var player:MediaPlayer?=null
 var shuffle=false; var likedOnly=false; var a=-1; var b=-1
 lateinit var list:ListView; lateinit var search:EditText; lateinit var now:TextView; lateinit var play:Button; lateinit var seek:SeekBar
 val handler=Handler(Looper.getMainLooper()); val prefs by lazy { getSharedPreferences("sidetrack",MODE_PRIVATE) }
 val permission get()=if(Build.VERSION.SDK_INT>=33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
 fun button(s:String, row:LinearLayout, action:()->Unit):Button { val v=Button(this);v.text=s;v.isAllCaps=false;v.setTextColor(Color.WHITE);v.setBackgroundColor(Color.rgb(85,43,130));row.addView(v,LinearLayout.LayoutParams(0,-2,1f));v.setOnClickListener{action()};return v }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
 val root=LinearLayout(this);root.orientation=LinearLayout.VERTICAL;root.setPadding(20,20,20,20);root.setBackgroundColor(Color.rgb(25,12,47));setContentView(root)
 val title=TextView(this);title.text="SIDETRACK";title.textSize=32f;title.setTextColor(Color.rgb(255,79,163));root.addView(title)
 val sub=TextView(this);sub.text="YOUR MUSIC. YOUR WAY.";sub.setTextColor(Color.rgb(62,230,208));root.addView(sub)
 fun row():LinearLayout { val v=LinearLayout(this);root.addView(v);return v }
 search=EditText(this);search.hint="Search your songs";search.setTextColor(Color.WHITE);search.setHintTextColor(Color.LTGRAY);root.addView(search)
 val tabs=row();button("All",tabs){likedOnly=false;refresh()};button("Liked",tabs){likedOnly=true;refresh()};button("♡ Like",tabs){if(current>=0){val s=likes();val id=songs[current].id.toString();if(!s.remove(id))s.add(id);prefs.edit().putStringSet("likes",s).apply();refresh()}}
 list=ListView(this);root.addView(list,LinearLayout.LayoutParams(-1,0,1f));list.setOnItemClickListener{_,_,i,_->start(shown[i])}
 now=TextView(this);now.text="Allow music access to start";now.setTextColor(Color.WHITE);root.addView(now)
 seek=SeekBar(this);root.addView(seek);seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,u:Boolean){if(u)player?.seekTo(v)};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){} })
 val loops=row();button("Loop start",loops){a=player?.currentPosition?:-1;b=-1};button("Loop end",loops){val p=player;if(p!=null&&a>=0&&p.currentPosition>a){b=p.currentPosition;p.seekTo(a)}};button("Clear loop",loops){a=-1;b=-1}
 val controls=row();button("Shuffle",controls){shuffle=!shuffle};button("Back",controls){step(-1)};play=button("Play",controls){val p=player;if(p==null)step(1) else {if(p.isPlaying)p.pause() else p.start();play.text=if(p.isPlaying)"Pause" else "Play"}};button("Next",controls){step(1)}
 search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){};override fun afterTextChanged(s:Editable?){refresh()}})
 handler.post(object:Runnable{override fun run(){player?.let{if(b>=0&&it.currentPosition>=b)it.seekTo(a);seek.progress=it.currentPosition};handler.postDelayed(this,250)}})
 if(checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(permission),1)
 }
 override fun onResume(){super.onResume();if(checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED)load()}
 override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)load() else now.text="Music permission is required"}
 fun load(){val out=mutableListOf<Song>();val base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
 try{contentResolver.query(base,arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE),"${MediaStore.Audio.Media.IS_MUSIC} != 0",null,MediaStore.Audio.Media.TITLE)?.use{while(it.moveToNext()){val id=it.getLong(0);out.add(Song(id,it.getString(1)?:"Unknown",ContentUris.withAppendedId(base,id)))}}}catch(e:SecurityException){now.text="Music access unavailable"}
 songs=out;refresh();if(songs.isEmpty())now.text="No music found" }
 fun likes()=prefs.getStringSet("likes",emptySet())!!.toMutableSet()
 fun refresh(){val l=likes();shown=songs.filter{it.title.contains(search.text.toString(),true)&&(!likedOnly||it.id.toString() in l)};list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,shown.map{(if(it.id.toString() in l)"♥ " else "")+it.title})}
 fun start(s:Song){player?.release();player=null;a=-1;b=-1;val p=MediaPlayer();try{p.setDataSource(this,s.uri);p.prepare();player=p;current=songs.indexOf(s);p.setOnCompletionListener{if(b>=0){p.seekTo(a);p.start()}else step(1)};p.start();seek.max=p.duration;now.text=s.title;play.text="Pause"}catch(e:Exception){p.release();now.text="Unable to play this song"}}
 fun step(d:Int){if(shown.isEmpty())return;val idx=shown.indexOf(songs.getOrNull(current));val next=if(shuffle)shown.indices.random() else Math.floorMod(idx+d,shown.size);start(shown[next])}
 override fun onDestroy(){handler.removeCallbacksAndMessages(null);player?.release();super.onDestroy()}
}