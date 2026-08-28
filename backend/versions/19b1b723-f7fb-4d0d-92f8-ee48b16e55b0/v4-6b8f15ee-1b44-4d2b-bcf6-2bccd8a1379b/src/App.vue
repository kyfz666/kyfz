<template>
  <main class="game-shell">
    <section class="game-card" aria-label="贪吃蛇小游戏">
      <header class="game-header">
        <div>
          <p class="eyebrow">SNAKE GAME</p>
          <h1>贪吃蛇</h1>
        </div>
        <div class="score-panel">
          <div class="score-item">
            <span>得分</span>
            <strong>{{ score }}</strong>
          </div>
          <div class="score-item best">
            <span>最高分</span>
            <strong>{{ bestScore }}</strong>
          </div>
        </div>
      </header>

      <div class="game-area">
        <div
          class="board"
          :style="{ '--cols': boardSize }"
          :class="{ 'is-paused': status === 'paused' }"
          role="grid"
          aria-label="贪吃蛇游戏棋盘"
        >
          <div
            v-for="cell in cells"
            :key="cell.key"
            class="cell"
            :class="getCellClass(cell.x, cell.y)"
            role="gridcell"
          >
            <span v-if="isFood(cell.x, cell.y)" class="food-icon">●</span>
          </div>

          <div v-if="status !== 'playing'" class="game-overlay">
            <div class="overlay-content">
              <div class="overlay-icon">
                {{ status === 'over' ? '☠' : status === 'won' ? '★' : status === 'paused' ? 'Ⅱ' : '🐍' }}
              </div>
              <h2>{{ statusTitle }}</h2>
              <p>{{ statusMessage }}</p>
              <button class="primary-button" type="button" @click="handleMainAction">
                {{ mainActionText }}
              </button>
            </div>
          </div>
        </div>

        <aside class="side-panel">
          <div class="status-card">
            <span class="status-light" :class="`status-${status}`"></span>
            <div>
              <small>游戏状态</small>
              <strong>{{ statusLabel }}</strong>
            </div>
          </div>

          <div class="instructions">
            <h3>游戏说明</h3>
            <p>吃掉红色食物让蛇变长，不要撞到墙壁或自己的身体。</p>
            <div class="key-list">
              <span><kbd>↑</kbd><kbd>↓</kbd><kbd>←</kbd><kbd>→</kbd> 移动</span>
              <span><kbd>空格</kbd> 暂停 / 继续</span>
            </div>
          </div>

          <button class="restart-button" type="button" @click="resetGame">
            ↻ 重新开始
          </button>
        </aside>
      </div>

      <div class="mobile-controls" aria-label="方向控制">
        <button type="button" aria-label="向上移动" @click="setDirection('up')">▲</button>
        <div>
          <button type="button" aria-label="向左移动" @click="setDirection('left')">◀</button>
          <button type="button" class="pause-button" aria-label="暂停或继续" @click="togglePause">
            {{ status === 'paused' ? '▶' : 'Ⅱ' }}
          </button>
          <button type="button" aria-label="向右移动" @click="setDirection('right')">▶</button>
        </div>
        <button type="button" aria-label="向下移动" @click="setDirection('down')">▼</button>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

type Direction = 'up' | 'down' | 'left' | 'right'
type GameStatus = 'ready' | 'playing' | 'paused' | 'over' | 'won'

interface Point {
  x: number
  y: number
}

const boardSize = 20
const speed = 125

const initialSnake = (): Point[] => [
  { x: 10, y: 10 },
  { x: 9, y: 10 },
  { x: 8, y: 10 }
]

const snake = ref<Point[]>(initialSnake())
const food = ref<Point | null>({ x: 15, y: 10 })
const direction = ref<Direction>('right')
const queuedDirection = ref<Direction>('right')
const status = ref<GameStatus>('ready')
const score = ref(0)
const bestScore = ref(0)
const canTurn = ref(true)

let gameTimer: ReturnType<typeof setInterval> | undefined

const cells = computed(() => {
  const result: Array<{ x: number; y: number; key: string }> = []

  for (let y = 0; y < boardSize; y++) {
    for (let x = 0; x < boardSize; x++) {
      result.push({ x, y, key: `${x}-${y}` })
    }
  }

  return result
})

const snakeCells = computed(() => new Set(snake.value.map(segment => `${segment.x}-${segment.y}`)))

const statusLabel = computed(() => {
  const labels: Record<GameStatus, string> = {
    ready: '准备开始',
    playing: '进行中',
    paused: '已暂停',
    over: '游戏结束',
    won: '挑战成功'
  }

  return labels[status.value]
})

const statusTitle = computed(() => {
  const titles: Record<GameStatus, string> = {
    ready: '准备好了吗？',
    playing: '',
    paused: '游戏暂停',
    over: '撞到啦！',
    won: '太厉害了！'
  }

  return titles[status.value]
})

const statusMessage = computed(() => {
  const messages: Record<GameStatus, string> = {
    ready: '使用方向键或下方按钮控制小蛇移动',
    playing: '',
    paused: '休息一下，随时可以继续。',
    over: `本次获得 ${score.value} 分，再来一次吧！`,
    won: '你已经吃遍了整个棋盘！'
  }

  return messages[status.value]
})

const mainActionText = computed(() => {
  if (status.value === 'paused') return '继续游戏'
  if (status.value === 'over' || status.value === 'won') return '再玩一次'
  return '开始游戏'
})

const getCellClass = (x: number, y: number) => {
  const key = `${x}-${y}`
  const head = snake.value[0]

  return {
    'cell--snake': snakeCells.value.has(key),
    'cell--head': head?.x === x && head?.y === y,
    [`head--${direction.value}`]: head?.x === x && head?.y === y,
    'cell--food': isFood(x, y)
  }
}

const isFood = (x: number, y: number) => {
  return food.value?.x === x && food.value?.y === y
}

const isOpposite = (first: Direction, second: Direction) => {
  return (
    (first === 'up' && second === 'down') ||
    (first === 'down' && second === 'up') ||
    (first === 'left' && second === 'right') ||
    (first === 'right' && second === 'left')
  )
}

const generateFood = (): Point | null => {
  const available: Point[] = []

  for (let y = 0; y < boardSize; y++) {
    for (let x = 0; x < boardSize; x++) {
      if (!snakeCells.value.has(`${x}-${y}`)) {
        available.push({ x, y })
      }
    }
  }

  if (!available.length) return null

  return available[Math.floor(Math.random() * available.length)]
}

const stopGameLoop = () => {
  if (gameTimer) {
    clearInterval(gameTimer)
    gameTimer = undefined
  }
}

const startGameLoop = () => {
  stopGameLoop()
  gameTimer = setInterval(moveSnake, speed)
}

const updateBestScore = () => {
  if (score.value > bestScore.value) {
    bestScore.value = score.value
    localStorage.setItem('snake-best-score', String(bestScore.value))
  }
}

const finishGame = (result: 'over' | 'won') => {
  status.value = result
  stopGameLoop()
  updateBestScore()
}

const moveSnake = () => {
  if (status.value !== 'playing') return

  direction.value = queuedDirection.value
  canTurn.value = true

  const head = snake.value[0]
  const nextHead = { ...head }

  if (direction.value === 'up') nextHead.y--
  if (direction.value === 'down') nextHead.y++
  if (direction.value === 'left') nextHead.x--
  if (direction.value === 'right') nextHead.x++

  const ateFood = isFood(nextHead.x, nextHead.y)
  const bodyToCheck = ateFood ? snake.value : snake.value.slice(0, -1)
  const hitWall =
    nextHead.x < 0 ||
    nextHead.x >= boardSize ||
    nextHead.y < 0 ||
    nextHead.y >= boardSize
  const hitSelf = bodyToCheck.some(segment => segment.x === nextHead.x && segment.y === nextHead.y)

  if (hitWall || hitSelf) {
    finishGame('over')
    return
  }

  const nextSnake = [nextHead, ...snake.value]

  if (ateFood) {
    score.value += 10
    food.value = generateFood()

    if (!food.value) {
      snake.value = nextSnake
      finishGame('won')
      return
    }
  } else {
    nextSnake.pop()
  }

  snake.value = nextSnake
}

const startGame = () => {
  if (status.value === 'over' || status.value === 'won') {
    resetGame()
  }

  status.value = 'playing'
  canTurn.value = true
  startGameLoop()
}

const togglePause = () => {
  if (status.value === 'playing') {
    status.value = 'paused'
    stopGameLoop()
    return
  }

  if (status.value === 'paused') {
    status.value = 'playing'
    startGameLoop()
  }
}

const handleMainAction = () => {
  if (status.value === 'paused') {
    togglePause()
  } else {
    startGame()
  }
}

const resetGame = () => {
  stopGameLoop()
  snake.value = initialSnake()
  food.value = { x: 15, y: 10 }
  direction.value = 'right'
  queuedDirection.value = 'right'
  score.value = 0
  canTurn.value = true
  status.value = 'ready'
}

const setDirection = (nextDirection: Direction) => {
  if (status.value === 'ready') {
    startGame()
  }

  if (status.value === 'paused' || status.value === 'over' || status.value === 'won') return
  if (!canTurn.value || isOpposite(direction.value, nextDirection)) return

  queuedDirection.value = nextDirection
  canTurn.value = false
}

const handleKeydown = (event: KeyboardEvent) => {
  const keyMap: Record<string, Direction> = {
    ArrowUp: 'up',
    ArrowDown: 'down',
    ArrowLeft: 'left',
    ArrowRight: 'right',
    w: 'up',
    W: 'up',
    s: 'down',
    S: 'down',
    a: 'left',
    A: 'left',
    d: 'right',
    D: 'right'
  }

  if (event.key in keyMap) {
    event.preventDefault()
    setDirection(keyMap[event.key])
  }

  if (event.code === 'Space') {
    event.preventDefault()

    if (status.value === 'ready') {
      startGame()
    } else if (status.value === 'playing' || status.value === 'paused') {
      togglePause()
    }
  }

  if (event.key === 'Enter' && (status.value === 'over' || status.value === 'won')) {
    resetGame()
    startGame()
  }
}

onMounted(() => {
  const savedBestScore = Number(localStorage.getItem('snake-best-score'))
  bestScore.value = Number.isFinite(savedBestScore) ? savedBestScore : 0
  window.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  stopGameLoop()
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Noto+Sans+SC:wght@400;500;600;700;800&family=Press+Start+2P&display=swap');

* {
  box-sizing: border-box;
}

.game-shell {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 28px 18px;
  color: #173d35;
  font-family: 'Noto Sans SC', sans-serif;
  background:
    radial-gradient(circle at 15% 12%, rgba(255, 217, 109, 0.55), transparent 25rem),
    radial-gradient(circle at 85% 88%, rgba(101, 203, 157, 0.48), transparent 28rem),
    #e8f6e8;
}

.game-card {
  width: min(100%, 940px);
  padding: 28px;
  border: 1px solid rgba(30, 94, 67, 0.12);
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 22px 60px rgba(35, 93, 67, 0.16);
  backdrop-filter: blur(12px);
}

.game-header,
.game-area {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.game-header {
  margin-bottom: 24px;
}

.eyebrow {
  margin: 0 0 4px;
  color: #56a878;
  font-family: 'Press Start 2P', monospace;
  font-size: 9px;
  letter-spacing: 1px;
}

h1 {
  margin: 0;
  color: #1e5841;
  font-size: clamp(28px, 5vw, 38px);
  letter-spacing: 3px;
}

.score-panel {
  display: flex;
  gap: 10px;
}

.score-item {
  min-width: 78px;
  padding: 9px 12px;
  border-radius: 14px;
  text-align: center;
  background: #e9f7ed;
}

.score-item.best {
  background: #fff4ce;
}

.score-item span,
.score-item small {
  display: block;
  color: #5f8273;
  font-size: 11px;
  font-weight: 600;
}

.score-item strong {
  display: block;
  color: #1c6847;
  font-family: 'Press Start 2P', monospace;
  font-size: 16px;
  line-height: 1.6;
}

.board {
  position: relative;
  display: grid;
  flex: 1;
  width: min(100%, 570px);
  aspect-ratio: 1;
  overflow: hidden;
  grid-template-columns: repeat(var(--cols), 1fr);
  border: 10px solid #2d7254;
  border-radius: 18px;
  background: #ccebd2;
  box-shadow: inset 0 0 0 4px rgba(255, 255, 255, 0.25), 0 12px 22px rgba(23, 88, 57, 0.15);
}

.cell {
  position: relative;
  min-width: 0;
  min-height: 0;
  border: 1px solid rgba(47, 122, 81, 0.08);
}

.cell:nth-child(odd) {
  background: rgba(255, 255, 255, 0.09);
}

.cell--snake {
  z-index: 1;
  margin: 1px;
  border-radius: 28%;
  background: linear-gradient(135deg, #55ba6f, #278957);
  box-shadow: inset 0 -2px 0 rgba(14, 91, 50, 0.2);
}

.cell--head {
  z-index: 2;
  border-radius: 38%;
  background: linear-gradient(135deg, #7ad77d, #289a56);
}

.cell--head::before,
.cell--head::after {
  position: absolute;
  top: 28%;
  width: 16%;
  height: 16%;
  border-radius: 50%;
  content: '';
  background: #18372b;
}

.head--right::before,
.head--right::after {
  right: 19%;
}

.head--right::before {
  top: 25%;
}

.head--right::after {
  top: 59%;
}

.head--left::before,
.head--left::after {
  left: 19%;
}

.head--left::before {
  top: 25%;
}

.head--left::after {
  top: 59%;
}

.head--up::before,
.head--up::after {
  top: 19%;
}

.head--up::before {
  left: 25%;
}

.head--up::after {
  left: 59%;
}

.head--down::before,
.head--down::after {
  bottom: 19%;
  top: auto;
}

.head--down::before {
  left: 25%;
}

.head--down::after {
  left: 59%;
}

.cell--food {
  z-index: 3;
  display: grid;
  place-items: center;
  margin: 2px;
  border-radius: 50%;
  background: #f35d57;
  box-shadow: inset -2px -2px 0 rgba(161, 37, 31, 0.22), 0 1px 3px rgba(144, 35, 30, 0.25);
}

.food-icon {
  color: #ffe7c2;
  font-size: clamp(5px, 1.1vw, 10px);
  line-height: 1;
}

.game-overlay {
  position: absolute;
  z-index: 10;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgba(18, 66, 45, 0.55);
  backdrop-filter: blur(3px);
}

.overlay-content {
  width: min(100%, 300px);
  padding: 25px 20px;
  border: 1px solid rgba(255, 255, 255, 0.55);
  border-radius: 20px;
  text-align: center;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 12px 30px rgba(12, 54, 36, 0.24);
}

.overlay-icon {
  margin-bottom: 8px;
  font-size: 35px;
}

.overlay-content h2 {
  margin: 0;
  color: #225d43;
  font-size: 23px;
}

.overlay-content p {
  margin: 8px 0 18px;
  color: #6b8378;
  font-size: 13px;
}

.primary-button,
.restart-button,
.mobile-controls button {
  border: 0;
  cursor: pointer;
  font-family: inherit;
  font-weight: 700;
  transition: transform 0.16s ease, filter 0.16s ease;
}

.primary-button:hover,
.restart-button:hover,
.mobile-controls button:hover {
  filter: brightness(1.06);
  transform: translateY(-2px);
}

.primary-button:active,
.restart-button:active,
.mobile-controls button:active {
  transform: translateY(0);
}

.primary-button {
  padding: 10px 20px;
  border-radius: 10px;
  color: white;
  background: #29955a;
}

.side-panel {
  display: flex;
  width: 245px;
  flex-direction: column;
  gap: 15px;
}

.status-card,
.instructions {
  padding: 16px;
  border: 1px solid #dceee0;
  border-radius: 16px;
  background: #f8fdf8;
}

.status-card {
  display: flex;
  align-items: center;
  gap: 11px;
}

.status-light {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #a9bfb2;
  box-shadow: 0 0 0 4px rgba(169, 191, 178, 0.18);
}

.status-playing {
  background: #3cb969;
  box-shadow: 0 0 0 4px rgba(60, 185, 105, 0.18);
}

.status-paused {
  background: #e9ad37;
  box-shadow: 0 0 0 4px rgba(233, 173, 55, 0.18);
}

.status-over {
  background: #e65d58;
  box-shadow: 0 0 0 4px rgba(230, 93, 88, 0.18);
}

.status-won {
  background: #e2aa20;
  box-shadow: 0 0 0 4px rgba(226, 170, 32, 0.18);
}

.status-card small {
  margin-bottom: 1px;
}

.status-card strong {
  color: #286246;
  font-size: 15px;
}

.instructions h3 {
  margin: 0 0 7px;
  color: #2b6749;
  font-size: 15px;
}

.instructions p {
  margin: 0 0 12px;
  color: #6a8175;
  font-size: 12px;
  line-height: 1.7;
}

.key-list {
  display: grid;
  gap: 8px;
  color: #567568;
  font-size: 11px;
}

kbd {
  display: inline-grid;
  min-width: 19px;
  height: 19px;
  place-items: center;
  margin-right: 2px;
  border: 1px solid #bfd7c4;
  border-bottom-width: 2px;
  border-radius: 4px;
  color: #347252;
  font-family: inherit;
  font-size: 10px;
  background: white;
}

.restart-button {
  padding: 12px;
  border-radius: 13px;
  color: #2d7952;
  background: #dff3e4;
}

.mobile-controls {
  display: none;
}

@media (max-width: 720px) {
  .game-card {
    padding: 18px;
    border-radius: 22px;
  }

  .game-area {
    flex-direction: column;
  }

  .board {
    width: min(100%, 520px);
  }

  .side-panel {
    display: grid;
    width: 100%;
    grid-template-columns: 1fr 1.5fr auto;
    align-items: stretch;
  }

  .restart-button {
    padding-inline: 16px;
  }
}

@media (max-width: 520px) {
  .game-shell {
    padding: 12px;
  }

  .game-header {
    align-items: flex-start;
  }

  .score-item {
    min-width: 62px;
    padding: 7px 8px;
  }

  .score-item strong {
    font-size: 13px;
  }

  .board {
    border-width: 7px;
    border-radius: 14px;
  }

  .side-panel {
    display: none;
  }

  .mobile-controls {
    display: grid;
    place-items: center;
    gap: 7px;
    margin-top: 18px;
  }

  .mobile-controls > div {
    display: flex;
    gap: 7px;
  }

  .mobile-controls button {
    width: 48px;
    height: 42px;
    border-radius: 11px;
    color: #276548;
    font-size: 17px;
    background: #dff3e4;
    box-shadow: 0 3px 0 #b7dec1;
  }

  .mobile-controls .pause-button {
    color: white;
    background: #2e965b;
    box-shadow: 0 3px 0 #1e6c40;
  }
}
</style>