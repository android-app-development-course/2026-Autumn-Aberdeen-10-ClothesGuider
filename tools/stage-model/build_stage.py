"""Blender entry point for the current reference mannequin and hollow garments."""
from pathlib import Path
source=Path(__file__).with_name('build_stage_v2.py')
exec(compile(source.read_text(),str(source),'exec'),{'__file__':str(source),'__name__':'__main__'})
