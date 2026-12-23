import { proto } from '../proto/game_proto'

export function errorCodeText(code: number | null | undefined): string {
  const E = proto.ErrorCode
  switch (code) {
    case E.ErrOk:
      return '成功'
    case E.ErrInvalidParam:
      return '请求参数不合法'
    case E.ErrNotLoggedIn:
      return '请先登录账号'
    case E.ErrServerBusy:
      return '服务器繁忙或跨服节点尚未就绪，请稍后重试'
    case E.LoginAlreadyLogin:
      return '账号已在其他区服/设备在线，已将旧连接踢下线，请再次点击登录'
    case E.LoginInvalidAccount:
      return '登录账号名不合法'
    case E.LoginSectorNotFound:
      return '目标区服不存在'
    case E.RoleLimitReached:
      return '本服角色数量已达上限（最多 3 个角色）'
    case E.RoleNameInvalid:
      return '角色昵称需为 2~12 个字符且不可包含敏感词'
    case E.RoleNameDuplicate:
      return '该角色昵称在本服已被使用，请换一个'
    case E.RoleNotFound:
      return '目标角色不存在'
    case E.ErrTransferInvalid:
      return '跨服传送令牌无效或已过期，请重新登录'
    case E.ErrCrossNotSupported:
      return '当前跨服节点不支持该操作'
    case E.ErrTransferInProgress:
      return '角色正在跨服传送中，请稍候'
    case E.MapNotFound:
      return '目标地图或副本不存在'
    case E.MapDoorTooFar:
      return '距离目标过远，请先走近一些'
    case E.MapSafeZoneNoPk:
      return '比奇城安全区内禁止玩家互相 PK！'
    case E.MapSkillOnCooldown:
      return '技能正在冷却中'
    case E.MapMpNotEnough:
      return '魔法值不足，请喝蓝药补充！'
    case E.MapSkillOutOfRange:
      return '目标超出施法距离'
    case E.MapRoleDead:
      return '角色已阵亡，请先选择复活'
    case E.MapRoleStunned:
      return '处于眩晕控制中，暂时无法行动'
    case E.MapCopyAlreadyMatch:
      return '已经在跨服副本匹配队列中'
    case E.MapRespawnCooldown:
      return '免费回城复活倒计时尚未结束'
    case E.MapLineNotSupported:
      return '当前地图不支持分线切换'
    case E.MapLineNotFound:
      return '目标分线不存在或已关闭（或队长不在当前地图）'
    case E.MapLineFull:
      return '目标分线人数已爆满，请选择其他分线'
    case E.MapLineCooldown:
      return '切换分线冷却中，请稍后再试'
    case E.MapLineSame:
      return '您当前已在该分线中'
    case E.MapRoleSilenced:
      return '处于沉默状态，暂时无法释放法术技能'
    case E.MapRoleDisarmed:
      return '处于缴械状态，暂时无法进行普攻'
    case E.MapSkillNoCharges:
      return '技能充能层数不足，请等待充能恢复'
    case E.MapSkillChanneling:
      return '正在引导或施法前摇中，无法释放其他技能'
    case E.MapRoleRooted:
      return '处于定身状态，暂时无法移动'
    case E.GoldNotEnough:
      return '金币不足'
    case E.BagFull:
      return '背包空间已满，请先清理背包'
    case E.ItemNotFound:
      return '未找到对应道具或药水已用尽'
    case E.SkillNotUnlocked:
      return '等级不足或尚未学习该技能'
    case E.ShopNotInSameMap:
      return '请前往商店所在地图后再购买'
    case E.SkillNotPassive:
      return '该技能不是可开关的被动或光环技能'
    case E.GmCommandNotFound:
      return 'GM 命令不存在，请核对命令名或别名'
    case E.GmParamInvalid:
      return 'GM 命令参数格式不合法，请参照帮助说明'
    case E.ChatEmptyContent:
      return '聊天内容不能为空'
    case E.ChatTooLong:
      return '聊天内容超过长度限制'
    case E.ChatRateLimited:
      return '发言过于频繁，请稍后再试'
    case E.ChatNotInTeam:
      return '您当前不在队伍中，无法在队伍频道发言'
    case E.TeamAlreadyIn:
      return '已在队伍中，请先退出当前队伍'
    case E.TeamNotIn:
      return '当前未加入任何队伍'
    case E.TeamNotFound:
      return '队伍不存在或已解散'
    case E.TeamFull:
      return '目标队伍人数已满'
    case E.TeamNotLeader:
      return '只有队长才能执行此操作'
    case E.TeamMemberNotFound:
      return '目标队员不在当前队伍中'
    case E.TeamTargetOffline:
      return '目标玩家当前不在线'
    case E.QuestNotCompleted:
      return '任务尚未达成或已领取奖励'
    case E.MailNotFound:
      return '没有可领取或可删除的邮件'
    case E.SignInAlreadyDone:
      return '今日已完成签到，请明日再来'
    case E.TitleNotUnlocked:
      return '尚未解锁该称号'
    default:
      return `操作失败 (code=${code ?? -1})`
  }
}
