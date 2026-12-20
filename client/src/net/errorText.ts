import { proto } from '../proto/game_proto'

/**
 * 五子棋业务错误码中文提示映射。
 */
export function errorCodeText(code: number | null | undefined): string {
  const E = proto.ErrorCode
  switch (code) {
    case E.ErrOk:
      return '成功'
    case E.ErrInvalidParam:
      return '参数不合法'
    case E.ErrNotLoggedIn:
      return '尚未登录'
    case E.ErrServerBusy:
      return '服务器繁忙，请稍后重试'
    case E.LoginAlreadyLogin:
      return '账号已在其他设备登录，已将旧连接踢下线，请重新点击登录'
    case E.LoginInvalidAccount:
      return '账号名不合法'
    case E.LoginSectorNotFound:
      return '目标区服不存在'
    case E.BeanNotEnough:
      return '豆子余额不足'
    case E.MatchAlreadyInQueue:
      return '您已在匹配队列中'
    case E.MatchNotInQueue:
      return '当前不在匹配队列中'
    case E.MatchAlreadyInRoom:
      return '您正在对局房间中'
    case E.GomokuRoomNotFound:
      return '五子棋房间不存在或已结束'
    case E.GomokuNotYourTurn:
      return '当前尚未轮到您落子'
    case E.GomokuCellOccupied:
      return '该位置已有棋子'
    case E.GomokuOutOfBounds:
      return '落子坐标超出棋盘范围'
    case E.GomokuAlreadyFinished:
      return '对局已经结束'
    case E.GomokuDrawAlreadyPending:
      return '已有待处理的求和申请'
    case E.GomokuDrawNoPending:
      return '当前无待处理的求和申请'
    case E.ChatEmptyContent:
      return '聊天内容不能为空'
    case E.ChatTooLong:
      return '聊天内容超过长度限制'
    case E.ChatNotInRoom:
      return '当前不在对局房间中'
    case E.GomokuReplayUnavailable:
      return '这盘棋谱已过期或不可查看'
    default:
      return `操作失败 (code=${code ?? -1})`
  }
}
