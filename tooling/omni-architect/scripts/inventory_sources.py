#!/usr/bin/env python3
"""Read-only complete container/ZIP inventory and page text-layer coverage.
WARNING: does not interpret all diagrams or validate table cells. Raw copyrighted text is NOT exported.
"""
from __future__ import annotations
import argparse, collections, datetime, hashlib, io, json, mimetypes, os, pathlib, re, sys, zipfile

MAX_MEMBER_SIZE=130*1024*1024
MAX_ZIP_RATIO=250
MAX_ZIP_DEPTH=3
MAX_TOTAL_UNPACKED=900*1024*1024

def sha(data):return hashlib.sha256(data).hexdigest()
def classify(name):
 s=name.casefold()
 if s.endswith('.ics'):return 'calendar'
 if re.search('complete magician|skinner',s):return 'correspondences_book'
 if re.search('hellenistic.astrology|ancient astrology',s):return 'astrology_book'
 if 'unified codex' in s or 'prompts' in s:return 'prior_concept_or_prompt'
 if re.search('astro|natal|chart|profect|solar|lunar|fixed|asteroid|comet|ephemeris|transit|harmonic|planet|arabic|lot|moon|paran',s):return 'chart_or_astronomy'
 return 'uncategorized_personal'

def analyze_pdf(data):
 try:import fitz
 except ImportError:return {'warning':'PyMuPDF unavailable, metadata analysis skipped'}
 out={}
 try:
  with fitz.open(stream=data,filetype='pdf') as doc:
   out['pdf_pages']=len(doc)
   toc=doc.get_toc(simple=True)
   out['toc_entries']=[{'level':lvl,'title':title,'pdf_page_1based':page} for lvl,title,page in toc]
   out['page_status']=[]
   for n,page in enumerate(doc):
    # A text layer does not mean that a chart or table has been understood or verified.
    t=page.get_text('text',sort=False)
    out['page_status'].append({'physical_page':n+1,'text_chars':len(t),'page_status':'text_inspected','image_xobjects':len(page.get_images(full=False))})
   out['machine_text_pages']=sum(x['text_chars']>=40 for x in out['page_status'])
   out['blank_or_sparse_text_pages']=len(doc)-out['machine_text_pages']
   out['table_or_graphics_review_needed']=True
 except Exception as e:out={'pdf_error':type(e).__name__+': '+str(e)[:200]}
 return out

def analyze_image(data):
 try:
  from PIL import Image
  with Image.open(io.BytesIO(data)) as im:return {'width_px':im.width,'height_px':im.height,'image_format':im.format}
 except Exception as e:return {'image_error':type(e).__name__+': '+str(e)[:120]}

def analyze_ics(data):
 t=data.decode('utf-8','replace');return {'vevent_count':t.upper().count('BEGIN:VEVENT'),'vtimezone_count':t.upper().count('BEGIN:VTIMEZONE'),'has_recurring_events':'RRULE:' in t.upper(),'timezone_definition_review_needed':True}

def main():
 ap=argparse.ArgumentParser();ap.add_argument('--books-dir');ap.add_argument('--personal-zip');ap.add_argument('--output',required=True);ap.add_argument('--max-depth',type=int,default=3); a=ap.parse_args()
 all_out=[];warnings=[];total_unpacked=0
 def handle(name,data,path,depth=0):
  nonlocal total_unpacked
  digest=sha(data);suf=pathlib.PurePosixPath(name).suffix.lower()
  rec={'schema_version':'1.0','id':'src_'+digest[:20],'name':name,'sha256':digest,'size_bytes':len(data),'media_type':mimetypes.guess_type(name)[0] or 'application/octet-stream','container_path':path,'archive_path':name if '!/' in path else None,'ingestion_state':'cataloged','private':True,'source_category':classify(name)}
  if suf=='.pdf':rec.update(analyze_pdf(data))
  elif suf in ('.png','.jpeg','.jpg','.webp'):rec.update(analyze_image(data))
  elif suf=='.ics':rec.update(analyze_ics(data))
  all_out.append(rec)
  if suf=='.zip' and depth<a.max_depth:
   try:
    with zipfile.ZipFile(io.BytesIO(data)) as z:
     for info in z.infolist():
      if info.is_dir():continue
      clean=pathlib.PurePosixPath(info.filename)
      if info.filename.startswith(('/', '\\')) or '..' in clean.parts or '\\' in info.filename: warnings.append('unsafe_zip_path '+str(info.filename));continue
      if info.file_size>MAX_MEMBER_SIZE or (info.compress_size and info.file_size/max(info.compress_size,1)>MAX_ZIP_RATIO):warnings.append('zip_member_exceeds_limit '+info.filename);continue
      if total_unpacked+info.file_size>MAX_TOTAL_UNPACKED:warnings.append('zip_total_size_limit');break
      try:b=z.read(info)
      except Exception as e:warnings.append('zip_member_error '+str(e)[:150]);continue
      total_unpacked+=len(b);handle(info.filename,b,path+'!/'+info.filename,depth+1)
   except Exception as e:warnings.append('zip_read_error '+str(e)[:150])
 for p in sorted(pathlib.Path(a.books_dir or '.').glob('*.pdf')) if a.books_dir else []:
  handle(p.name,p.read_bytes(),str(p))
 if a.personal_zip:
  p=pathlib.Path(a.personal_zip);handle(p.name,p.read_bytes(),str(p))
 counts=dict(collections.Counter(x['source_category'] for x in all_out));types=dict(collections.Counter(pathlib.PurePosixPath(x['name']).suffix.lower() for x in all_out))
 data={'schema_version':'1.0','created_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'status':'METADATA_AND_MACHINE_TEXT_COVERAGE_ONLY_NOT_DEEP_MINED','total_records_including_archives':len(all_out),'counts_by_category':counts,'counts_by_extension':types,'duplicate_hash_groups':[ [x['name'] for x in all_out if x['sha256']==v] for v,c in collections.Counter(x['sha256'] for x in all_out).items() if c>1 ],'warnings':warnings,'sources':all_out}
 out=pathlib.Path(a.output);out.parent.mkdir(parents=True,exist_ok=True);out.write_text(json.dumps(data,indent=2,ensure_ascii=False),encoding='utf-8');print(f'Wrote {out}: {len(all_out)} records, {sum(x.get("pdf_pages",0) for x in all_out)} PDF pages; {len(warnings)} warnings. Machine-text inspection only.')
if __name__=='__main__':main()
