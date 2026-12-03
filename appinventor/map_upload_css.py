import re
import os

css_path = r'd:\AppGenie-Test-V2\appinventor\appengine\war\static\css\Ya.css'
with open(css_path, 'r', encoding='utf-8') as f:
    css = f.read()

prefixes = [
    "project-upload-dialog"
]

def process_chunk(chunk):
    lines = chunk.split('\n')
    new_lines = []
    
    for line in lines:
        if '.create-project-dialog' in line and not line.strip().startswith('/*'):
            suffix = ""
            if line.endswith('{'):
                suffix = " {"
                line = line[:-1].rstrip()
            elif line.endswith(','):
                suffix = ","
                line = line[:-1].rstrip()
            
            new_sels = []
            new_sels.append(line)
            for p in prefixes:
                new_sels.append(line.replace('create-project-dialog', p))
            
            new_line = ",\n".join(new_sels) + suffix
            new_lines.append(new_line)
        else:
            new_lines.append(line)
            
    return '\n'.join(new_lines)

# Find the block we want to process.
lines = css.split('\n')
start_idx = 0
for i, l in enumerate(lines):
    if '/* --- New Create Project Dialog Design --- */' in l:
        start_idx = i
        break

end_idx = 0
for i in range(start_idx, len(lines)):
    if '/* Shake Animation for Input */' in lines[i]:
        end_idx = i
        break

chunk = '\n'.join(lines[start_idx:end_idx])
new_chunk = process_chunk(chunk)

new_css = '\n'.join(lines[:start_idx]) + '\n' + new_chunk + '\n' + '\n'.join(lines[end_idx:])

# append new upload specific css to bottom of file
new_css += """

/* Project Upload Dialog Specfic Styles */
.project-upload-dialog {
  border-top-left-radius: 12px !important;
  border-top-right-radius: 12px !important;
  border-bottom-left-radius: 12px !important;
  border-bottom-right-radius: 12px !important;
}

.project-upload-dialog-title-text {
  font-family: 'Roboto', sans-serif;
  font-size: 16px;
  font-weight: 700;
  color: #1A237E;
  margin-top: 10px;
}

.project-upload-dashed-area {
  border: 1.5px dashed #CBD5E1;
  border-radius: 8px;
  display: flex !important;
  flex-direction: column !important;
  align-items: center !important;
  justify-content: center !important;
  padding: 40px 20px;
  position: relative;
  background-color: #FAFAFA;
  height: 220px;
  cursor: pointer;
  box-sizing: border-box;
  margin-top: 10px;
}

.project-upload-dashed-area:hover {
  background-color: #F1F5F9;
}

.project-upload-cloud-icon {
  width: 48px;
  height: 48px;
  margin-bottom: 12px;
}

.project-upload-hint {
  font-family: 'Roboto', sans-serif;
  font-size: 14px;
  color: #475569;
  text-align: center;
}

.project-upload-link {
  color: #3b82f6;
  text-decoration: underline;
  cursor: pointer;
}

.project-upload-ext {
  font-family: 'Roboto', sans-serif;
  font-size: 12px;
  color: #94A3B8;
  margin-top: 8px;
}

.project-upload-hidden-input {
  position: absolute !important;
  top: 0;
  left: 0;
  width: 100% !important;
  height: 100% !important;
  opacity: 0 !important;
  cursor: pointer !important;
  display: block !important;
  margin: 0 !important;
  padding: 0 !important;
  z-index: 10;
}

.project-upload-dialog-left-pane {
  background-color: white;
  border-right: 1px solid #E2E8F0;
  padding: 40px 0px;
}

.project-upload-dialog-right-pane {
  background-color: #F8FAFC;
  border-bottom-right-radius: 12px;
  border-top-right-radius: 12px;
}

.project-upload-dialog-content {
  padding: 0px !important;
  gap: 0px !important;
  height: 310px;
}

.project-upload-dialog-inputs-wrapper {
  padding: 20px 32px 0px 32px;
}

.project-upload-dialog-actions-wrapper {
  background-color: white;
  padding: 16px 24px;
  border-top: 1px solid #E2E8F0;
  margin: 0px !important;
  border-bottom-right-radius: 12px;
}

.project-upload-dialog-next-button {
  background-color: #2563EB !important; /* Blue OK button */
  color: white !important;
  box-shadow: none !important;
}

.project-upload-dialog-next-button:hover {
  background-color: #1D4ED8 !important;
}
"""

with open(css_path, 'w', encoding='utf-8') as f:
    f.write(new_css)

print("CSS updated successfully")
