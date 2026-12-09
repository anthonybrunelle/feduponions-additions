-- VAULT-OS: the bunker terminal's file browser. Runs when the computer turns on.
-- Up/Down to pick, Enter to open. It can't be closed: Ctrl+T does nothing.
local ROOT = "bunker"
if not fs.isDir(ROOT) then return end -- no vault lock attached
os.pullEvent = os.pullEventRaw -- ignore "terminate" (also covers read() and sleep())
local w, h = term.getSize()
local TOP = 3          -- header on line 1, blank line 2, content from line 3
local rows = h - TOP  -- leaves the last line for the footer

local function center(y, text)
  text = text:sub(1, w)
  term.setCursorPos(math.floor((w - #text) / 2) + 1, y)
  term.write(text)
end

local function header(title)
  term.setBackgroundColor(colors.black)
  term.clear()
  term.setCursorPos(1, 1)
  term.setBackgroundColor(colors.white)
  term.setTextColor(colors.black)
  term.clearLine()
  center(1, "VAULT-OS | " .. title)
  term.setBackgroundColor(colors.black)
  term.setTextColor(colors.white)
end

local function footer(text)
  term.setTextColor(colors.lightGray)
  center(h, text)
  term.setTextColor(colors.white)
end

-- Splits text into lines that fit the screen, breaking at spaces
local function wrap(text)
  local width = w - 2
  local lines = {}
  for line in (text .. "\n"):gmatch("(.-)\r?\n") do
    if line == "" then lines[#lines + 1] = "" end
    while #line > 0 do
      if #line <= width then
        lines[#lines + 1] = line
        break
      end
      local cut = line:sub(1, width + 1):match(".*() ")
      if not cut or cut < 2 then cut = width + 1 end
      lines[#lines + 1] = line:sub(1, cut - 1)
      line = line:sub(cut):gsub("^ +", "")
    end
  end
  return lines
end

local function view(path)
  local file = fs.open(path, "r")
  local text = file.readAll() or ""
  file.close()
  local lines = wrap((text:gsub("%s+$", "")))
  local top = 1
  local last = math.max(1, #lines - rows + 1)
  while true do
    header("/" .. path)
    for i = 1, rows do
      local line = lines[top + i - 1]
      if not line then break end
      term.setCursorPos(2, TOP + i - 1) -- 1 column margin each side
      term.write(line)
    end
    footer(#lines > rows and "Up/Down: scroll  Enter: back" or "Enter: back")
    local _, key = os.pullEvent("key")
    if key == keys.up then
      top = math.max(1, top - 1)
    elseif key == keys.down then
      top = math.min(last, top + 1)
    elseif key == keys.enter or key == keys.backspace then
      return
    end
  end
end

local function enterPassword()
  header("ENTER PASSWORD")
  term.setCursorPos(1, 3)
  print("Type the password and press Enter.")
  print("Leave it blank to go back.")
  print()
  term.write("> ")
  local guess = read()
  if guess == "" then return end
  print()
  local lock = peripheral.find("bunker_lock")
  if not lock then
    print("ERROR: no vault lock connected.")
  else
    local ok, err = pcall(lock.unlock, guess)
    if ok then
      print("ACCESS GRANTED")
      print("Vault opening...")
      sleep(3)
      return
    end
    print((tostring(err):gsub("^.-:%d+: ", "")))
  end
  footer("Press any key")
  os.pullEvent("key")
end

-- Folders first, then files. Subfolders start with a way back up; the top level ends with the password prompt.
local function entries(dir)
  local list = {}
  if dir ~= ROOT then list[#list + 1] = { label = "..  (back)", up = true } end
  local names = fs.list(dir)
  table.sort(names)
  for _, name in ipairs(names) do
    if fs.isDir(fs.combine(dir, name)) then list[#list + 1] = { label = "[" .. name .. "]", name = name, dir = true } end
  end
  for _, name in ipairs(names) do
    if not fs.isDir(fs.combine(dir, name)) then list[#list + 1] = { label = name, name = name } end
  end
  if dir == ROOT then list[#list + 1] = { label = "> ENTER PASSWORD", password = true } end
  return list
end

local dir, selected, scroll = ROOT, 1, 0
while true do
  local list = entries(dir)
  selected = math.max(1, math.min(selected, #list))
  if selected <= scroll then
    scroll = selected - 1
  elseif selected > scroll + rows then
    scroll = selected - rows
  end

  header("/" .. dir)
  for i = 1, rows do
    local entry = list[scroll + i]
    if not entry then break end
    -- The selector bar runs from column 3 to w - 2, so it never touches the sides
    local label = (" " .. entry.label):sub(1, w - 4)
    term.setCursorPos(3, TOP + i - 1)
    if scroll + i == selected then
      term.setBackgroundColor(colors.lightGray)
      term.setTextColor(colors.black)
      term.write(label .. (" "):rep(w - 4 - #label))
      term.setBackgroundColor(colors.black)
      term.setTextColor(colors.white)
    else
      term.write(label)
    end
  end
  footer("Up/Down: select  Enter: open")

  local _, key = os.pullEvent("key")
  if key == keys.up then
    selected = selected > 1 and selected - 1 or #list
  elseif key == keys.down then
    selected = selected < #list and selected + 1 or 1
  elseif key == keys.enter then
    local entry = list[selected]
    if entry.up then
      dir, selected, scroll = fs.getDir(dir), 1, 0
    elseif entry.dir then
      dir, selected, scroll = fs.combine(dir, entry.name), 1, 0
    elseif entry.password then
      enterPassword()
    else
      view(fs.combine(dir, entry.name))
    end
  end
end
