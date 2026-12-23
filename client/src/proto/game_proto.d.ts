import * as $protobuf from "protobufjs";
import Long = require("long");
/** Namespace proto. */
export namespace proto {

    /** Properties of a ChatSendReq. */
    interface IChatSendReq {

        /** ChatSendReq channel */
        channel?: (proto.ChatChannel|null);

        /** ChatSendReq content */
        content?: (string|null);
    }

    /** Represents a ChatSendReq. */
    class ChatSendReq implements IChatSendReq {

        /**
         * Constructs a new ChatSendReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatSendReq);

        /** ChatSendReq channel. */
        public channel: proto.ChatChannel;

        /** ChatSendReq content. */
        public content: string;

        /**
         * Creates a new ChatSendReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatSendReq instance
         */
        public static create(properties?: proto.IChatSendReq): proto.ChatSendReq;

        /**
         * Encodes the specified ChatSendReq message. Does not implicitly {@link proto.ChatSendReq.verify|verify} messages.
         * @param message ChatSendReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatSendReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatSendReq message, length delimited. Does not implicitly {@link proto.ChatSendReq.verify|verify} messages.
         * @param message ChatSendReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatSendReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatSendReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatSendReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatSendReq;

        /**
         * Decodes a ChatSendReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatSendReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatSendReq;

        /**
         * Verifies a ChatSendReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatSendReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatSendReq
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatSendReq;

        /**
         * Creates a plain object from a ChatSendReq message. Also converts values to other types if specified.
         * @param message ChatSendReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatSendReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatSendReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatSendReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatSendResp. */
    interface IChatSendResp {

        /** ChatSendResp code */
        code?: (proto.ErrorCode|null);

        /** ChatSendResp message */
        message?: (proto.IChatMessage|null);
    }

    /** Represents a ChatSendResp. */
    class ChatSendResp implements IChatSendResp {

        /**
         * Constructs a new ChatSendResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatSendResp);

        /** ChatSendResp code. */
        public code: proto.ErrorCode;

        /** ChatSendResp message. */
        public message?: (proto.IChatMessage|null);

        /**
         * Creates a new ChatSendResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatSendResp instance
         */
        public static create(properties?: proto.IChatSendResp): proto.ChatSendResp;

        /**
         * Encodes the specified ChatSendResp message. Does not implicitly {@link proto.ChatSendResp.verify|verify} messages.
         * @param message ChatSendResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatSendResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatSendResp message, length delimited. Does not implicitly {@link proto.ChatSendResp.verify|verify} messages.
         * @param message ChatSendResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatSendResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatSendResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatSendResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatSendResp;

        /**
         * Decodes a ChatSendResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatSendResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatSendResp;

        /**
         * Verifies a ChatSendResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatSendResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatSendResp
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatSendResp;

        /**
         * Creates a plain object from a ChatSendResp message. Also converts values to other types if specified.
         * @param message ChatSendResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatSendResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatSendResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatSendResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatHistoryReq. */
    interface IChatHistoryReq {

        /** ChatHistoryReq channel */
        channel?: (proto.ChatChannel|null);

        /** ChatHistoryReq limit */
        limit?: (number|null);
    }

    /** Represents a ChatHistoryReq. */
    class ChatHistoryReq implements IChatHistoryReq {

        /**
         * Constructs a new ChatHistoryReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatHistoryReq);

        /** ChatHistoryReq channel. */
        public channel: proto.ChatChannel;

        /** ChatHistoryReq limit. */
        public limit: number;

        /**
         * Creates a new ChatHistoryReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatHistoryReq instance
         */
        public static create(properties?: proto.IChatHistoryReq): proto.ChatHistoryReq;

        /**
         * Encodes the specified ChatHistoryReq message. Does not implicitly {@link proto.ChatHistoryReq.verify|verify} messages.
         * @param message ChatHistoryReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatHistoryReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatHistoryReq message, length delimited. Does not implicitly {@link proto.ChatHistoryReq.verify|verify} messages.
         * @param message ChatHistoryReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatHistoryReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatHistoryReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatHistoryReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatHistoryReq;

        /**
         * Decodes a ChatHistoryReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatHistoryReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatHistoryReq;

        /**
         * Verifies a ChatHistoryReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatHistoryReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatHistoryReq
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatHistoryReq;

        /**
         * Creates a plain object from a ChatHistoryReq message. Also converts values to other types if specified.
         * @param message ChatHistoryReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatHistoryReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatHistoryReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatHistoryReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatHistoryResp. */
    interface IChatHistoryResp {

        /** ChatHistoryResp code */
        code?: (proto.ErrorCode|null);

        /** ChatHistoryResp channel */
        channel?: (proto.ChatChannel|null);

        /** ChatHistoryResp messages */
        messages?: (proto.IChatMessage[]|null);
    }

    /** Represents a ChatHistoryResp. */
    class ChatHistoryResp implements IChatHistoryResp {

        /**
         * Constructs a new ChatHistoryResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatHistoryResp);

        /** ChatHistoryResp code. */
        public code: proto.ErrorCode;

        /** ChatHistoryResp channel. */
        public channel: proto.ChatChannel;

        /** ChatHistoryResp messages. */
        public messages: proto.IChatMessage[];

        /**
         * Creates a new ChatHistoryResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatHistoryResp instance
         */
        public static create(properties?: proto.IChatHistoryResp): proto.ChatHistoryResp;

        /**
         * Encodes the specified ChatHistoryResp message. Does not implicitly {@link proto.ChatHistoryResp.verify|verify} messages.
         * @param message ChatHistoryResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatHistoryResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatHistoryResp message, length delimited. Does not implicitly {@link proto.ChatHistoryResp.verify|verify} messages.
         * @param message ChatHistoryResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatHistoryResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatHistoryResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatHistoryResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatHistoryResp;

        /**
         * Decodes a ChatHistoryResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatHistoryResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatHistoryResp;

        /**
         * Verifies a ChatHistoryResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatHistoryResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatHistoryResp
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatHistoryResp;

        /**
         * Creates a plain object from a ChatHistoryResp message. Also converts values to other types if specified.
         * @param message ChatHistoryResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatHistoryResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatHistoryResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatHistoryResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatMessagePush. */
    interface IChatMessagePush {

        /** ChatMessagePush message */
        message?: (proto.IChatMessage|null);
    }

    /** Represents a ChatMessagePush. */
    class ChatMessagePush implements IChatMessagePush {

        /**
         * Constructs a new ChatMessagePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatMessagePush);

        /** ChatMessagePush message. */
        public message?: (proto.IChatMessage|null);

        /**
         * Creates a new ChatMessagePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatMessagePush instance
         */
        public static create(properties?: proto.IChatMessagePush): proto.ChatMessagePush;

        /**
         * Encodes the specified ChatMessagePush message. Does not implicitly {@link proto.ChatMessagePush.verify|verify} messages.
         * @param message ChatMessagePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatMessagePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatMessagePush message, length delimited. Does not implicitly {@link proto.ChatMessagePush.verify|verify} messages.
         * @param message ChatMessagePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatMessagePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatMessagePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatMessagePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatMessagePush;

        /**
         * Decodes a ChatMessagePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatMessagePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatMessagePush;

        /**
         * Verifies a ChatMessagePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatMessagePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatMessagePush
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatMessagePush;

        /**
         * Creates a plain object from a ChatMessagePush message. Also converts values to other types if specified.
         * @param message ChatMessagePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatMessagePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatMessagePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatMessagePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SystemMarqueePush. */
    interface ISystemMarqueePush {

        /** SystemMarqueePush text */
        text?: (string|null);

        /** SystemMarqueePush category */
        category?: (string|null);
    }

    /** Represents a SystemMarqueePush. */
    class SystemMarqueePush implements ISystemMarqueePush {

        /**
         * Constructs a new SystemMarqueePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISystemMarqueePush);

        /** SystemMarqueePush text. */
        public text: string;

        /** SystemMarqueePush category. */
        public category: string;

        /**
         * Creates a new SystemMarqueePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SystemMarqueePush instance
         */
        public static create(properties?: proto.ISystemMarqueePush): proto.SystemMarqueePush;

        /**
         * Encodes the specified SystemMarqueePush message. Does not implicitly {@link proto.SystemMarqueePush.verify|verify} messages.
         * @param message SystemMarqueePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISystemMarqueePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SystemMarqueePush message, length delimited. Does not implicitly {@link proto.SystemMarqueePush.verify|verify} messages.
         * @param message SystemMarqueePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISystemMarqueePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SystemMarqueePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SystemMarqueePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SystemMarqueePush;

        /**
         * Decodes a SystemMarqueePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SystemMarqueePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SystemMarqueePush;

        /**
         * Verifies a SystemMarqueePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SystemMarqueePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SystemMarqueePush
         */
        public static fromObject(object: { [k: string]: any }): proto.SystemMarqueePush;

        /**
         * Creates a plain object from a SystemMarqueePush message. Also converts values to other types if specified.
         * @param message SystemMarqueePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SystemMarqueePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SystemMarqueePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SystemMarqueePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** ChatChannel enum. */
    enum ChatChannel {
        ChatUnknown = 0,
        ChatWorld = 1,
        ChatMap = 2,
        ChatTeam = 3,
        ChatSystem = 4
    }

    /** Properties of a ChatMessage. */
    interface IChatMessage {

        /** ChatMessage messageId */
        messageId?: (number|Long|null);

        /** ChatMessage channel */
        channel?: (proto.ChatChannel|null);

        /** ChatMessage senderId */
        senderId?: (number|Long|null);

        /** ChatMessage senderSectorId */
        senderSectorId?: (number|null);

        /** ChatMessage senderName */
        senderName?: (string|null);

        /** ChatMessage senderHeroId */
        senderHeroId?: (number|null);

        /** ChatMessage senderTitleId */
        senderTitleId?: (number|null);

        /** ChatMessage content */
        content?: (string|null);

        /** ChatMessage sentAtMillis */
        sentAtMillis?: (number|Long|null);
    }

    /** Represents a ChatMessage. */
    class ChatMessage implements IChatMessage {

        /**
         * Constructs a new ChatMessage.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatMessage);

        /** ChatMessage messageId. */
        public messageId: (number|Long);

        /** ChatMessage channel. */
        public channel: proto.ChatChannel;

        /** ChatMessage senderId. */
        public senderId: (number|Long);

        /** ChatMessage senderSectorId. */
        public senderSectorId: number;

        /** ChatMessage senderName. */
        public senderName: string;

        /** ChatMessage senderHeroId. */
        public senderHeroId: number;

        /** ChatMessage senderTitleId. */
        public senderTitleId: number;

        /** ChatMessage content. */
        public content: string;

        /** ChatMessage sentAtMillis. */
        public sentAtMillis: (number|Long);

        /**
         * Creates a new ChatMessage instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatMessage instance
         */
        public static create(properties?: proto.IChatMessage): proto.ChatMessage;

        /**
         * Encodes the specified ChatMessage message. Does not implicitly {@link proto.ChatMessage.verify|verify} messages.
         * @param message ChatMessage message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatMessage, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatMessage message, length delimited. Does not implicitly {@link proto.ChatMessage.verify|verify} messages.
         * @param message ChatMessage message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatMessage, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatMessage message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatMessage
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatMessage;

        /**
         * Decodes a ChatMessage message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatMessage
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatMessage;

        /**
         * Verifies a ChatMessage message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatMessage message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatMessage
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatMessage;

        /**
         * Creates a plain object from a ChatMessage message. Also converts values to other types if specified.
         * @param message ChatMessage
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatMessage, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatMessage to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatMessage
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** ErrorCode enum. */
    enum ErrorCode {
        ErrOk = 0,
        ErrUnknown = 1,
        ErrInvalidParam = 2,
        ErrNotLoggedIn = 3,
        ErrServerBusy = 4,
        LoginAlreadyLogin = 100,
        LoginInvalidAccount = 101,
        LoginSectorNotFound = 102,
        RoleLimitReached = 103,
        RoleNameInvalid = 104,
        RoleNameDuplicate = 105,
        RoleNotFound = 106,
        ErrTransferInvalid = 107,
        ErrCrossNotSupported = 108,
        ErrTransferInProgress = 109,
        MapNotFound = 200,
        MapDoorTooFar = 201,
        MapSafeZoneNoPk = 202,
        MapSkillOnCooldown = 203,
        MapMpNotEnough = 204,
        MapSkillOutOfRange = 205,
        MapRoleDead = 206,
        MapRoleStunned = 207,
        MapCopyAlreadyMatch = 208,
        MapRespawnCooldown = 209,
        MapLineNotSupported = 210,
        MapLineNotFound = 211,
        MapLineFull = 212,
        MapLineCooldown = 213,
        MapLineSame = 214,
        MapRoleSilenced = 215,
        MapRoleDisarmed = 216,
        MapSkillNoCharges = 217,
        MapSkillChanneling = 218,
        MapRoleRooted = 219,
        GoldNotEnough = 300,
        BagFull = 301,
        ItemNotFound = 302,
        SkillNotUnlocked = 303,
        ShopNotInSameMap = 304,
        SkillNotPassive = 305,
        GmCommandNotFound = 306,
        GmParamInvalid = 307,
        ChatEmptyContent = 400,
        ChatTooLong = 401,
        ChatRateLimited = 402,
        ChatNotInTeam = 403,
        TeamAlreadyIn = 500,
        TeamNotIn = 501,
        TeamNotFound = 502,
        TeamFull = 503,
        TeamNotLeader = 504,
        TeamMemberNotFound = 505,
        TeamTargetOffline = 506,
        QuestNotCompleted = 600,
        MailNotFound = 601,
        SignInAlreadyDone = 602,
        TitleNotUnlocked = 603
    }

    /** Properties of a ClientMsg. */
    interface IClientMsg {

        /** ClientMsg msgId */
        msgId?: (proto.MsgId|null);

        /** ClientMsg body */
        body?: (Uint8Array|null);
    }

    /** Represents a ClientMsg. */
    class ClientMsg implements IClientMsg {

        /**
         * Constructs a new ClientMsg.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IClientMsg);

        /** ClientMsg msgId. */
        public msgId: proto.MsgId;

        /** ClientMsg body. */
        public body: Uint8Array;

        /**
         * Creates a new ClientMsg instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ClientMsg instance
         */
        public static create(properties?: proto.IClientMsg): proto.ClientMsg;

        /**
         * Encodes the specified ClientMsg message. Does not implicitly {@link proto.ClientMsg.verify|verify} messages.
         * @param message ClientMsg message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IClientMsg, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ClientMsg message, length delimited. Does not implicitly {@link proto.ClientMsg.verify|verify} messages.
         * @param message ClientMsg message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IClientMsg, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ClientMsg message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ClientMsg
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ClientMsg;

        /**
         * Decodes a ClientMsg message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ClientMsg
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ClientMsg;

        /**
         * Verifies a ClientMsg message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ClientMsg message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ClientMsg
         */
        public static fromObject(object: { [k: string]: any }): proto.ClientMsg;

        /**
         * Creates a plain object from a ClientMsg message. Also converts values to other types if specified.
         * @param message ClientMsg
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ClientMsg, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ClientMsg to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ClientMsg
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** LoginType enum. */
    enum LoginType {
        LoginUnknown = 0,
        LoginDebug = 1
    }

    /** Properties of a SectorInfo. */
    interface ISectorInfo {

        /** SectorInfo sectorId */
        sectorId?: (number|null);

        /** SectorInfo sectorName */
        sectorName?: (string|null);

        /** SectorInfo status */
        status?: (number|null);
    }

    /** Represents a SectorInfo. */
    class SectorInfo implements ISectorInfo {

        /**
         * Constructs a new SectorInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISectorInfo);

        /** SectorInfo sectorId. */
        public sectorId: number;

        /** SectorInfo sectorName. */
        public sectorName: string;

        /** SectorInfo status. */
        public status: number;

        /**
         * Creates a new SectorInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SectorInfo instance
         */
        public static create(properties?: proto.ISectorInfo): proto.SectorInfo;

        /**
         * Encodes the specified SectorInfo message. Does not implicitly {@link proto.SectorInfo.verify|verify} messages.
         * @param message SectorInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISectorInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SectorInfo message, length delimited. Does not implicitly {@link proto.SectorInfo.verify|verify} messages.
         * @param message SectorInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISectorInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SectorInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SectorInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SectorInfo;

        /**
         * Decodes a SectorInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SectorInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SectorInfo;

        /**
         * Verifies a SectorInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SectorInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SectorInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.SectorInfo;

        /**
         * Creates a plain object from a SectorInfo message. Also converts values to other types if specified.
         * @param message SectorInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SectorInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SectorInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SectorInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleSummary. */
    interface IRoleSummary {

        /** RoleSummary roleId */
        roleId?: (number|Long|null);

        /** RoleSummary heroId */
        heroId?: (number|null);

        /** RoleSummary level */
        level?: (number|null);

        /** RoleSummary nickname */
        nickname?: (string|null);

        /** RoleSummary power */
        power?: (number|null);

        /** RoleSummary mapId */
        mapId?: (number|null);
    }

    /** Represents a RoleSummary. */
    class RoleSummary implements IRoleSummary {

        /**
         * Constructs a new RoleSummary.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleSummary);

        /** RoleSummary roleId. */
        public roleId: (number|Long);

        /** RoleSummary heroId. */
        public heroId: number;

        /** RoleSummary level. */
        public level: number;

        /** RoleSummary nickname. */
        public nickname: string;

        /** RoleSummary power. */
        public power: number;

        /** RoleSummary mapId. */
        public mapId: number;

        /**
         * Creates a new RoleSummary instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleSummary instance
         */
        public static create(properties?: proto.IRoleSummary): proto.RoleSummary;

        /**
         * Encodes the specified RoleSummary message. Does not implicitly {@link proto.RoleSummary.verify|verify} messages.
         * @param message RoleSummary message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleSummary, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleSummary message, length delimited. Does not implicitly {@link proto.RoleSummary.verify|verify} messages.
         * @param message RoleSummary message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleSummary, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleSummary message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleSummary
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleSummary;

        /**
         * Decodes a RoleSummary message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleSummary
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleSummary;

        /**
         * Verifies a RoleSummary message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleSummary message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleSummary
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleSummary;

        /**
         * Creates a plain object from a RoleSummary message. Also converts values to other types if specified.
         * @param message RoleSummary
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleSummary, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleSummary to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleSummary
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagItem. */
    interface IBagItem {

        /** BagItem index */
        index?: (number|null);

        /** BagItem itemId */
        itemId?: (number|null);

        /** BagItem num */
        num?: (number|null);
    }

    /** Represents a BagItem. */
    class BagItem implements IBagItem {

        /**
         * Constructs a new BagItem.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagItem);

        /** BagItem index. */
        public index: number;

        /** BagItem itemId. */
        public itemId: number;

        /** BagItem num. */
        public num: number;

        /**
         * Creates a new BagItem instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagItem instance
         */
        public static create(properties?: proto.IBagItem): proto.BagItem;

        /**
         * Encodes the specified BagItem message. Does not implicitly {@link proto.BagItem.verify|verify} messages.
         * @param message BagItem message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagItem, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagItem message, length delimited. Does not implicitly {@link proto.BagItem.verify|verify} messages.
         * @param message BagItem message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagItem, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagItem message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagItem
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagItem;

        /**
         * Decodes a BagItem message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagItem
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagItem;

        /**
         * Verifies a BagItem message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagItem message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagItem
         */
        public static fromObject(object: { [k: string]: any }): proto.BagItem;

        /**
         * Creates a plain object from a BagItem message. Also converts values to other types if specified.
         * @param message BagItem
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagItem, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagItem to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagItem
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a QuickPotionSlot. */
    interface IQuickPotionSlot {

        /** QuickPotionSlot itemId */
        itemId?: (number|null);

        /** QuickPotionSlot num */
        num?: (number|null);
    }

    /** Represents a QuickPotionSlot. */
    class QuickPotionSlot implements IQuickPotionSlot {

        /**
         * Constructs a new QuickPotionSlot.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IQuickPotionSlot);

        /** QuickPotionSlot itemId. */
        public itemId: number;

        /** QuickPotionSlot num. */
        public num: number;

        /**
         * Creates a new QuickPotionSlot instance using the specified properties.
         * @param [properties] Properties to set
         * @returns QuickPotionSlot instance
         */
        public static create(properties?: proto.IQuickPotionSlot): proto.QuickPotionSlot;

        /**
         * Encodes the specified QuickPotionSlot message. Does not implicitly {@link proto.QuickPotionSlot.verify|verify} messages.
         * @param message QuickPotionSlot message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IQuickPotionSlot, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified QuickPotionSlot message, length delimited. Does not implicitly {@link proto.QuickPotionSlot.verify|verify} messages.
         * @param message QuickPotionSlot message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IQuickPotionSlot, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a QuickPotionSlot message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns QuickPotionSlot
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.QuickPotionSlot;

        /**
         * Decodes a QuickPotionSlot message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns QuickPotionSlot
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.QuickPotionSlot;

        /**
         * Verifies a QuickPotionSlot message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a QuickPotionSlot message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns QuickPotionSlot
         */
        public static fromObject(object: { [k: string]: any }): proto.QuickPotionSlot;

        /**
         * Creates a plain object from a QuickPotionSlot message. Also converts values to other types if specified.
         * @param message QuickPotionSlot
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.QuickPotionSlot, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this QuickPotionSlot to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for QuickPotionSlot
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of an EquipSlots. */
    interface IEquipSlots {

        /** EquipSlots weapon */
        weapon?: (number|null);

        /** EquipSlots armorPhysical */
        armorPhysical?: (number|null);

        /** EquipSlots armorMagic */
        armorMagic?: (number|null);

        /** EquipSlots hpAdd */
        hpAdd?: (number|null);

        /** EquipSlots mpAdd */
        mpAdd?: (number|null);
    }

    /** Represents an EquipSlots. */
    class EquipSlots implements IEquipSlots {

        /**
         * Constructs a new EquipSlots.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IEquipSlots);

        /** EquipSlots weapon. */
        public weapon: number;

        /** EquipSlots armorPhysical. */
        public armorPhysical: number;

        /** EquipSlots armorMagic. */
        public armorMagic: number;

        /** EquipSlots hpAdd. */
        public hpAdd: number;

        /** EquipSlots mpAdd. */
        public mpAdd: number;

        /**
         * Creates a new EquipSlots instance using the specified properties.
         * @param [properties] Properties to set
         * @returns EquipSlots instance
         */
        public static create(properties?: proto.IEquipSlots): proto.EquipSlots;

        /**
         * Encodes the specified EquipSlots message. Does not implicitly {@link proto.EquipSlots.verify|verify} messages.
         * @param message EquipSlots message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IEquipSlots, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified EquipSlots message, length delimited. Does not implicitly {@link proto.EquipSlots.verify|verify} messages.
         * @param message EquipSlots message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IEquipSlots, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an EquipSlots message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns EquipSlots
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.EquipSlots;

        /**
         * Decodes an EquipSlots message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns EquipSlots
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.EquipSlots;

        /**
         * Verifies an EquipSlots message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an EquipSlots message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns EquipSlots
         */
        public static fromObject(object: { [k: string]: any }): proto.EquipSlots;

        /**
         * Creates a plain object from an EquipSlots message. Also converts values to other types if specified.
         * @param message EquipSlots
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.EquipSlots, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this EquipSlots to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for EquipSlots
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a QuestProgress. */
    interface IQuestProgress {

        /** QuestProgress questId */
        questId?: (number|null);

        /** QuestProgress progress */
        progress?: (number|null);

        /** QuestProgress state */
        state?: (number|null);
    }

    /** Represents a QuestProgress. */
    class QuestProgress implements IQuestProgress {

        /**
         * Constructs a new QuestProgress.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IQuestProgress);

        /** QuestProgress questId. */
        public questId: number;

        /** QuestProgress progress. */
        public progress: number;

        /** QuestProgress state. */
        public state: number;

        /**
         * Creates a new QuestProgress instance using the specified properties.
         * @param [properties] Properties to set
         * @returns QuestProgress instance
         */
        public static create(properties?: proto.IQuestProgress): proto.QuestProgress;

        /**
         * Encodes the specified QuestProgress message. Does not implicitly {@link proto.QuestProgress.verify|verify} messages.
         * @param message QuestProgress message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IQuestProgress, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified QuestProgress message, length delimited. Does not implicitly {@link proto.QuestProgress.verify|verify} messages.
         * @param message QuestProgress message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IQuestProgress, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a QuestProgress message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns QuestProgress
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.QuestProgress;

        /**
         * Decodes a QuestProgress message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns QuestProgress
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.QuestProgress;

        /**
         * Verifies a QuestProgress message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a QuestProgress message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns QuestProgress
         */
        public static fromObject(object: { [k: string]: any }): proto.QuestProgress;

        /**
         * Creates a plain object from a QuestProgress message. Also converts values to other types if specified.
         * @param message QuestProgress
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.QuestProgress, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this QuestProgress to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for QuestProgress
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailInfo. */
    interface IMailInfo {

        /** MailInfo mailId */
        mailId?: (number|Long|null);

        /** MailInfo title */
        title?: (string|null);

        /** MailInfo content */
        content?: (string|null);

        /** MailInfo gold */
        gold?: (number|Long|null);

        /** MailInfo itemId */
        itemId?: (number|null);

        /** MailInfo itemNum */
        itemNum?: (number|null);

        /** MailInfo claimed */
        claimed?: (boolean|null);

        /** MailInfo createdAtMillis */
        createdAtMillis?: (number|Long|null);
    }

    /** Represents a MailInfo. */
    class MailInfo implements IMailInfo {

        /**
         * Constructs a new MailInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailInfo);

        /** MailInfo mailId. */
        public mailId: (number|Long);

        /** MailInfo title. */
        public title: string;

        /** MailInfo content. */
        public content: string;

        /** MailInfo gold. */
        public gold: (number|Long);

        /** MailInfo itemId. */
        public itemId: number;

        /** MailInfo itemNum. */
        public itemNum: number;

        /** MailInfo claimed. */
        public claimed: boolean;

        /** MailInfo createdAtMillis. */
        public createdAtMillis: (number|Long);

        /**
         * Creates a new MailInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailInfo instance
         */
        public static create(properties?: proto.IMailInfo): proto.MailInfo;

        /**
         * Encodes the specified MailInfo message. Does not implicitly {@link proto.MailInfo.verify|verify} messages.
         * @param message MailInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailInfo message, length delimited. Does not implicitly {@link proto.MailInfo.verify|verify} messages.
         * @param message MailInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailInfo;

        /**
         * Decodes a MailInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailInfo;

        /**
         * Verifies a MailInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.MailInfo;

        /**
         * Creates a plain object from a MailInfo message. Also converts values to other types if specified.
         * @param message MailInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SignInStatus. */
    interface ISignInStatus {

        /** SignInStatus totalDays */
        totalDays?: (number|null);

        /** SignInStatus signedToday */
        signedToday?: (boolean|null);

        /** SignInStatus lastSignDay */
        lastSignDay?: (string|null);
    }

    /** Represents a SignInStatus. */
    class SignInStatus implements ISignInStatus {

        /**
         * Constructs a new SignInStatus.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISignInStatus);

        /** SignInStatus totalDays. */
        public totalDays: number;

        /** SignInStatus signedToday. */
        public signedToday: boolean;

        /** SignInStatus lastSignDay. */
        public lastSignDay: string;

        /**
         * Creates a new SignInStatus instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SignInStatus instance
         */
        public static create(properties?: proto.ISignInStatus): proto.SignInStatus;

        /**
         * Encodes the specified SignInStatus message. Does not implicitly {@link proto.SignInStatus.verify|verify} messages.
         * @param message SignInStatus message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISignInStatus, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SignInStatus message, length delimited. Does not implicitly {@link proto.SignInStatus.verify|verify} messages.
         * @param message SignInStatus message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISignInStatus, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SignInStatus message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SignInStatus
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SignInStatus;

        /**
         * Decodes a SignInStatus message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SignInStatus
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SignInStatus;

        /**
         * Verifies a SignInStatus message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SignInStatus message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SignInStatus
         */
        public static fromObject(object: { [k: string]: any }): proto.SignInStatus;

        /**
         * Creates a plain object from a SignInStatus message. Also converts values to other types if specified.
         * @param message SignInStatus
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SignInStatus, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SignInStatus to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SignInStatus
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerDetail. */
    interface IPlayerDetail {

        /** PlayerDetail roleId */
        roleId?: (number|Long|null);

        /** PlayerDetail sectorId */
        sectorId?: (number|null);

        /** PlayerDetail sectorName */
        sectorName?: (string|null);

        /** PlayerDetail nickname */
        nickname?: (string|null);

        /** PlayerDetail heroId */
        heroId?: (number|null);

        /** PlayerDetail level */
        level?: (number|null);

        /** PlayerDetail exp */
        exp?: (number|null);

        /** PlayerDetail nextLevelExp */
        nextLevelExp?: (number|null);

        /** PlayerDetail gold */
        gold?: (number|Long|null);

        /** PlayerDetail power */
        power?: (number|null);

        /** PlayerDetail hp */
        hp?: (number|null);

        /** PlayerDetail hpMax */
        hpMax?: (number|null);

        /** PlayerDetail mp */
        mp?: (number|null);

        /** PlayerDetail mpMax */
        mpMax?: (number|null);

        /** PlayerDetail attack */
        attack?: (number|null);

        /** PlayerDetail armorP */
        armorP?: (number|null);

        /** PlayerDetail armorM */
        armorM?: (number|null);

        /** PlayerDetail mapId */
        mapId?: (number|null);

        /** PlayerDetail mapIndex */
        mapIndex?: (number|Long|null);

        /** PlayerDetail isCrossMap */
        isCrossMap?: (boolean|null);

        /** PlayerDetail x */
        x?: (number|null);

        /** PlayerDetail y */
        y?: (number|null);

        /** PlayerDetail bag */
        bag?: (proto.IBagItem[]|null);

        /** PlayerDetail equip */
        equip?: (proto.IEquipSlots|null);

        /** PlayerDetail learnedSkills */
        learnedSkills?: (number[]|null);

        /** PlayerDetail skillSlots */
        skillSlots?: (number[]|null);

        /** PlayerDetail hpSlot */
        hpSlot?: (proto.IQuickPotionSlot|null);

        /** PlayerDetail mpSlot */
        mpSlot?: (proto.IQuickPotionSlot|null);

        /** PlayerDetail equippedTitleId */
        equippedTitleId?: (number|null);

        /** PlayerDetail unlockedTitles */
        unlockedTitles?: (number[]|null);

        /** PlayerDetail quests */
        quests?: (proto.IQuestProgress[]|null);

        /** PlayerDetail signIn */
        signIn?: (proto.ISignInStatus|null);

        /** PlayerDetail unreadMailCount */
        unreadMailCount?: (number|null);

        /** PlayerDetail teamId */
        teamId?: (number|Long|null);

        /** PlayerDetail disabledPassives */
        disabledPassives?: (number[]|null);
    }

    /** Represents a PlayerDetail. */
    class PlayerDetail implements IPlayerDetail {

        /**
         * Constructs a new PlayerDetail.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerDetail);

        /** PlayerDetail roleId. */
        public roleId: (number|Long);

        /** PlayerDetail sectorId. */
        public sectorId: number;

        /** PlayerDetail sectorName. */
        public sectorName: string;

        /** PlayerDetail nickname. */
        public nickname: string;

        /** PlayerDetail heroId. */
        public heroId: number;

        /** PlayerDetail level. */
        public level: number;

        /** PlayerDetail exp. */
        public exp: number;

        /** PlayerDetail nextLevelExp. */
        public nextLevelExp: number;

        /** PlayerDetail gold. */
        public gold: (number|Long);

        /** PlayerDetail power. */
        public power: number;

        /** PlayerDetail hp. */
        public hp: number;

        /** PlayerDetail hpMax. */
        public hpMax: number;

        /** PlayerDetail mp. */
        public mp: number;

        /** PlayerDetail mpMax. */
        public mpMax: number;

        /** PlayerDetail attack. */
        public attack: number;

        /** PlayerDetail armorP. */
        public armorP: number;

        /** PlayerDetail armorM. */
        public armorM: number;

        /** PlayerDetail mapId. */
        public mapId: number;

        /** PlayerDetail mapIndex. */
        public mapIndex: (number|Long);

        /** PlayerDetail isCrossMap. */
        public isCrossMap: boolean;

        /** PlayerDetail x. */
        public x: number;

        /** PlayerDetail y. */
        public y: number;

        /** PlayerDetail bag. */
        public bag: proto.IBagItem[];

        /** PlayerDetail equip. */
        public equip?: (proto.IEquipSlots|null);

        /** PlayerDetail learnedSkills. */
        public learnedSkills: number[];

        /** PlayerDetail skillSlots. */
        public skillSlots: number[];

        /** PlayerDetail hpSlot. */
        public hpSlot?: (proto.IQuickPotionSlot|null);

        /** PlayerDetail mpSlot. */
        public mpSlot?: (proto.IQuickPotionSlot|null);

        /** PlayerDetail equippedTitleId. */
        public equippedTitleId: number;

        /** PlayerDetail unlockedTitles. */
        public unlockedTitles: number[];

        /** PlayerDetail quests. */
        public quests: proto.IQuestProgress[];

        /** PlayerDetail signIn. */
        public signIn?: (proto.ISignInStatus|null);

        /** PlayerDetail unreadMailCount. */
        public unreadMailCount: number;

        /** PlayerDetail teamId. */
        public teamId: (number|Long);

        /** PlayerDetail disabledPassives. */
        public disabledPassives: number[];

        /**
         * Creates a new PlayerDetail instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerDetail instance
         */
        public static create(properties?: proto.IPlayerDetail): proto.PlayerDetail;

        /**
         * Encodes the specified PlayerDetail message. Does not implicitly {@link proto.PlayerDetail.verify|verify} messages.
         * @param message PlayerDetail message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerDetail, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerDetail message, length delimited. Does not implicitly {@link proto.PlayerDetail.verify|verify} messages.
         * @param message PlayerDetail message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerDetail, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerDetail message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerDetail
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerDetail;

        /**
         * Decodes a PlayerDetail message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerDetail
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerDetail;

        /**
         * Verifies a PlayerDetail message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerDetail message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerDetail
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerDetail;

        /**
         * Creates a plain object from a PlayerDetail message. Also converts values to other types if specified.
         * @param message PlayerDetail
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerDetail, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerDetail to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerDetail
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** MsgId enum. */
    enum MsgId {
        MsgNone = 0,
        MsgHeartBeatReq = 101,
        MsgHeartBeatResp = 102,
        MsgAccountLoginReq = 103,
        MsgAccountLoginResp = 104,
        MsgRoleCreateReq = 105,
        MsgRoleCreateResp = 106,
        MsgRoleDeleteReq = 107,
        MsgRoleDeleteResp = 108,
        MsgRoleRandomNameReq = 109,
        MsgRoleRandomNameResp = 110,
        MsgPlayerLoginReq = 111,
        MsgPlayerLoginResp = 112,
        MsgTransferLoginReq = 113,
        MsgTransferLoginResp = 114,
        MsgAccountFailPush = 150,
        MsgAccountLogoutPush = 152,
        MsgPlayerLoginFinishPush = 154,
        MsgPlayerInfoPush = 156,
        MsgGameTimeSyncPush = 158,
        MsgPlayerDayChangedPush = 162,
        MsgCrossTransferPush = 164,
        MsgMapEnterReq = 201,
        MsgMapEnterResp = 202,
        MsgMapMoveReq = 203,
        MsgMapMoveResp = 204,
        MsgMapUseSkillReq = 205,
        MsgMapUseSkillResp = 206,
        MsgMapChangeMapReq = 207,
        MsgMapChangeMapResp = 208,
        MsgMapPickItemReq = 209,
        MsgMapPickItemResp = 210,
        MsgMapInspectPlayerReq = 211,
        MsgMapInspectPlayerResp = 212,
        MsgMapCopyMatchStartReq = 213,
        MsgMapCopyMatchStartResp = 214,
        MsgMapCopyMatchCancelReq = 215,
        MsgMapCopyMatchCancelResp = 216,
        MsgMapRespawnReq = 217,
        MsgMapRespawnResp = 218,
        MsgMapLineListReq = 219,
        MsgMapLineListResp = 220,
        MsgMapSwitchLineReq = 221,
        MsgMapSwitchLineResp = 222,
        MsgMapInterruptSkillReq = 223,
        MsgMapInterruptSkillResp = 224,
        MsgMapEntityChangePush = 250,
        MsgMapMovePush = 252,
        MsgMapSkillCastPush = 254,
        MsgMapSkillTickPush = 256,
        MsgMapSkillOverPush = 258,
        MsgMapBuffChangePush = 260,
        MsgMapEntityStatPush = 262,
        MsgMapSwitchPush = 264,
        MsgMapCopyMatchSuccessPush = 266,
        MsgMapBossStatusPush = 268,
        MsgMapPlayerDeadPush = 270,
        MsgMapSkillEffectPush = 272,
        MsgMapNumericSyncPush = 274,
        MsgMapSkillStatePush = 276,
        MsgBagSwapPosReq = 301,
        MsgBagSwapPosResp = 302,
        MsgBagEquipItemReq = 303,
        MsgBagEquipItemResp = 304,
        MsgBagDeleteItemReq = 305,
        MsgBagDeleteItemResp = 306,
        MsgBagDropItemReq = 307,
        MsgBagDropItemResp = 308,
        MsgUsePotionReq = 309,
        MsgUsePotionResp = 310,
        MsgSkillLearnReq = 311,
        MsgSkillLearnResp = 312,
        MsgSkillEquipReq = 313,
        MsgSkillEquipResp = 314,
        MsgShopBuyReq = 315,
        MsgShopBuyResp = 316,
        MsgGmCommandReq = 317,
        MsgGmCommandResp = 318,
        MsgSkillTogglePassiveReq = 319,
        MsgSkillTogglePassiveResp = 320,
        MsgSkillEquipBatchReq = 321,
        MsgSkillEquipBatchResp = 322,
        MsgGmListReq = 323,
        MsgGmListResp = 324,
        MsgChatSendReq = 401,
        MsgChatSendResp = 402,
        MsgChatHistoryReq = 403,
        MsgChatHistoryResp = 404,
        MsgChatMessagePush = 450,
        MsgSystemMarqueePush = 452,
        MsgTeamListReq = 501,
        MsgTeamListResp = 502,
        MsgTeamCreateReq = 503,
        MsgTeamCreateResp = 504,
        MsgTeamJoinReq = 505,
        MsgTeamJoinResp = 506,
        MsgTeamLeaveReq = 507,
        MsgTeamLeaveResp = 508,
        MsgTeamKickReq = 509,
        MsgTeamKickResp = 510,
        MsgTeamTransferLeaderReq = 511,
        MsgTeamTransferLeaderResp = 512,
        MsgTeamInviteReq = 513,
        MsgTeamInviteResp = 514,
        MsgTeamRespondInviteReq = 515,
        MsgTeamRespondInviteResp = 516,
        MsgTeamUpdatePush = 550,
        MsgTeamInvitePush = 552,
        MsgQuestClaimReq = 601,
        MsgQuestClaimResp = 602,
        MsgMailListReq = 603,
        MsgMailListResp = 604,
        MsgMailClaimReq = 605,
        MsgMailClaimResp = 606,
        MsgMailDeleteReq = 607,
        MsgMailDeleteResp = 608,
        MsgSignInClaimReq = 609,
        MsgSignInClaimResp = 610,
        MsgTitleEquipReq = 611,
        MsgTitleEquipResp = 612,
        MsgQuestUpdatePush = 650,
        MsgMailNewPush = 652,
        MsgRankListReq = 701,
        MsgRankListResp = 702
    }

    /** Properties of a HeartBeatReq. */
    interface IHeartBeatReq {

        /** HeartBeatReq clientTime */
        clientTime?: (number|Long|null);
    }

    /** Represents a HeartBeatReq. */
    class HeartBeatReq implements IHeartBeatReq {

        /**
         * Constructs a new HeartBeatReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IHeartBeatReq);

        /** HeartBeatReq clientTime. */
        public clientTime: (number|Long);

        /**
         * Creates a new HeartBeatReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns HeartBeatReq instance
         */
        public static create(properties?: proto.IHeartBeatReq): proto.HeartBeatReq;

        /**
         * Encodes the specified HeartBeatReq message. Does not implicitly {@link proto.HeartBeatReq.verify|verify} messages.
         * @param message HeartBeatReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IHeartBeatReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified HeartBeatReq message, length delimited. Does not implicitly {@link proto.HeartBeatReq.verify|verify} messages.
         * @param message HeartBeatReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IHeartBeatReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a HeartBeatReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns HeartBeatReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.HeartBeatReq;

        /**
         * Decodes a HeartBeatReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns HeartBeatReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.HeartBeatReq;

        /**
         * Verifies a HeartBeatReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a HeartBeatReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns HeartBeatReq
         */
        public static fromObject(object: { [k: string]: any }): proto.HeartBeatReq;

        /**
         * Creates a plain object from a HeartBeatReq message. Also converts values to other types if specified.
         * @param message HeartBeatReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.HeartBeatReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this HeartBeatReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for HeartBeatReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a HeartBeatResp. */
    interface IHeartBeatResp {

        /** HeartBeatResp serverTime */
        serverTime?: (number|Long|null);
    }

    /** Represents a HeartBeatResp. */
    class HeartBeatResp implements IHeartBeatResp {

        /**
         * Constructs a new HeartBeatResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IHeartBeatResp);

        /** HeartBeatResp serverTime. */
        public serverTime: (number|Long);

        /**
         * Creates a new HeartBeatResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns HeartBeatResp instance
         */
        public static create(properties?: proto.IHeartBeatResp): proto.HeartBeatResp;

        /**
         * Encodes the specified HeartBeatResp message. Does not implicitly {@link proto.HeartBeatResp.verify|verify} messages.
         * @param message HeartBeatResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IHeartBeatResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified HeartBeatResp message, length delimited. Does not implicitly {@link proto.HeartBeatResp.verify|verify} messages.
         * @param message HeartBeatResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IHeartBeatResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a HeartBeatResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns HeartBeatResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.HeartBeatResp;

        /**
         * Decodes a HeartBeatResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns HeartBeatResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.HeartBeatResp;

        /**
         * Verifies a HeartBeatResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a HeartBeatResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns HeartBeatResp
         */
        public static fromObject(object: { [k: string]: any }): proto.HeartBeatResp;

        /**
         * Creates a plain object from a HeartBeatResp message. Also converts values to other types if specified.
         * @param message HeartBeatResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.HeartBeatResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this HeartBeatResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for HeartBeatResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of an AccountLoginReq. */
    interface IAccountLoginReq {

        /** AccountLoginReq loginType */
        loginType?: (proto.LoginType|null);

        /** AccountLoginReq loginName */
        loginName?: (string|null);

        /** AccountLoginReq token */
        token?: (string|null);
    }

    /** Represents an AccountLoginReq. */
    class AccountLoginReq implements IAccountLoginReq {

        /**
         * Constructs a new AccountLoginReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IAccountLoginReq);

        /** AccountLoginReq loginType. */
        public loginType: proto.LoginType;

        /** AccountLoginReq loginName. */
        public loginName: string;

        /** AccountLoginReq token. */
        public token: string;

        /**
         * Creates a new AccountLoginReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns AccountLoginReq instance
         */
        public static create(properties?: proto.IAccountLoginReq): proto.AccountLoginReq;

        /**
         * Encodes the specified AccountLoginReq message. Does not implicitly {@link proto.AccountLoginReq.verify|verify} messages.
         * @param message AccountLoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IAccountLoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified AccountLoginReq message, length delimited. Does not implicitly {@link proto.AccountLoginReq.verify|verify} messages.
         * @param message AccountLoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IAccountLoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an AccountLoginReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns AccountLoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.AccountLoginReq;

        /**
         * Decodes an AccountLoginReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns AccountLoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.AccountLoginReq;

        /**
         * Verifies an AccountLoginReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an AccountLoginReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns AccountLoginReq
         */
        public static fromObject(object: { [k: string]: any }): proto.AccountLoginReq;

        /**
         * Creates a plain object from an AccountLoginReq message. Also converts values to other types if specified.
         * @param message AccountLoginReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.AccountLoginReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this AccountLoginReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for AccountLoginReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of an AccountLoginResp. */
    interface IAccountLoginResp {

        /** AccountLoginResp accountId */
        accountId?: (string|null);

        /** AccountLoginResp sectorId */
        sectorId?: (number|null);

        /** AccountLoginResp sectorName */
        sectorName?: (string|null);

        /** AccountLoginResp roles */
        roles?: (proto.IRoleSummary[]|null);

        /** AccountLoginResp lastRoleId */
        lastRoleId?: (number|Long|null);
    }

    /** Represents an AccountLoginResp. */
    class AccountLoginResp implements IAccountLoginResp {

        /**
         * Constructs a new AccountLoginResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IAccountLoginResp);

        /** AccountLoginResp accountId. */
        public accountId: string;

        /** AccountLoginResp sectorId. */
        public sectorId: number;

        /** AccountLoginResp sectorName. */
        public sectorName: string;

        /** AccountLoginResp roles. */
        public roles: proto.IRoleSummary[];

        /** AccountLoginResp lastRoleId. */
        public lastRoleId: (number|Long);

        /**
         * Creates a new AccountLoginResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns AccountLoginResp instance
         */
        public static create(properties?: proto.IAccountLoginResp): proto.AccountLoginResp;

        /**
         * Encodes the specified AccountLoginResp message. Does not implicitly {@link proto.AccountLoginResp.verify|verify} messages.
         * @param message AccountLoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IAccountLoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified AccountLoginResp message, length delimited. Does not implicitly {@link proto.AccountLoginResp.verify|verify} messages.
         * @param message AccountLoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IAccountLoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an AccountLoginResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns AccountLoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.AccountLoginResp;

        /**
         * Decodes an AccountLoginResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns AccountLoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.AccountLoginResp;

        /**
         * Verifies an AccountLoginResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an AccountLoginResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns AccountLoginResp
         */
        public static fromObject(object: { [k: string]: any }): proto.AccountLoginResp;

        /**
         * Creates a plain object from an AccountLoginResp message. Also converts values to other types if specified.
         * @param message AccountLoginResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.AccountLoginResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this AccountLoginResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for AccountLoginResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleCreateReq. */
    interface IRoleCreateReq {

        /** RoleCreateReq heroId */
        heroId?: (number|null);

        /** RoleCreateReq nickname */
        nickname?: (string|null);
    }

    /** Represents a RoleCreateReq. */
    class RoleCreateReq implements IRoleCreateReq {

        /**
         * Constructs a new RoleCreateReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleCreateReq);

        /** RoleCreateReq heroId. */
        public heroId: number;

        /** RoleCreateReq nickname. */
        public nickname: string;

        /**
         * Creates a new RoleCreateReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleCreateReq instance
         */
        public static create(properties?: proto.IRoleCreateReq): proto.RoleCreateReq;

        /**
         * Encodes the specified RoleCreateReq message. Does not implicitly {@link proto.RoleCreateReq.verify|verify} messages.
         * @param message RoleCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleCreateReq message, length delimited. Does not implicitly {@link proto.RoleCreateReq.verify|verify} messages.
         * @param message RoleCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleCreateReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleCreateReq;

        /**
         * Decodes a RoleCreateReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleCreateReq;

        /**
         * Verifies a RoleCreateReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleCreateReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleCreateReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleCreateReq;

        /**
         * Creates a plain object from a RoleCreateReq message. Also converts values to other types if specified.
         * @param message RoleCreateReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleCreateReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleCreateReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleCreateReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleCreateResp. */
    interface IRoleCreateResp {

        /** RoleCreateResp code */
        code?: (proto.ErrorCode|null);

        /** RoleCreateResp role */
        role?: (proto.IRoleSummary|null);
    }

    /** Represents a RoleCreateResp. */
    class RoleCreateResp implements IRoleCreateResp {

        /**
         * Constructs a new RoleCreateResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleCreateResp);

        /** RoleCreateResp code. */
        public code: proto.ErrorCode;

        /** RoleCreateResp role. */
        public role?: (proto.IRoleSummary|null);

        /**
         * Creates a new RoleCreateResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleCreateResp instance
         */
        public static create(properties?: proto.IRoleCreateResp): proto.RoleCreateResp;

        /**
         * Encodes the specified RoleCreateResp message. Does not implicitly {@link proto.RoleCreateResp.verify|verify} messages.
         * @param message RoleCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleCreateResp message, length delimited. Does not implicitly {@link proto.RoleCreateResp.verify|verify} messages.
         * @param message RoleCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleCreateResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleCreateResp;

        /**
         * Decodes a RoleCreateResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleCreateResp;

        /**
         * Verifies a RoleCreateResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleCreateResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleCreateResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleCreateResp;

        /**
         * Creates a plain object from a RoleCreateResp message. Also converts values to other types if specified.
         * @param message RoleCreateResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleCreateResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleCreateResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleCreateResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleDeleteReq. */
    interface IRoleDeleteReq {

        /** RoleDeleteReq roleId */
        roleId?: (number|Long|null);
    }

    /** Represents a RoleDeleteReq. */
    class RoleDeleteReq implements IRoleDeleteReq {

        /**
         * Constructs a new RoleDeleteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleDeleteReq);

        /** RoleDeleteReq roleId. */
        public roleId: (number|Long);

        /**
         * Creates a new RoleDeleteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleDeleteReq instance
         */
        public static create(properties?: proto.IRoleDeleteReq): proto.RoleDeleteReq;

        /**
         * Encodes the specified RoleDeleteReq message. Does not implicitly {@link proto.RoleDeleteReq.verify|verify} messages.
         * @param message RoleDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleDeleteReq message, length delimited. Does not implicitly {@link proto.RoleDeleteReq.verify|verify} messages.
         * @param message RoleDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleDeleteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleDeleteReq;

        /**
         * Decodes a RoleDeleteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleDeleteReq;

        /**
         * Verifies a RoleDeleteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleDeleteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleDeleteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleDeleteReq;

        /**
         * Creates a plain object from a RoleDeleteReq message. Also converts values to other types if specified.
         * @param message RoleDeleteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleDeleteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleDeleteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleDeleteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleDeleteResp. */
    interface IRoleDeleteResp {

        /** RoleDeleteResp code */
        code?: (proto.ErrorCode|null);

        /** RoleDeleteResp roleId */
        roleId?: (number|Long|null);
    }

    /** Represents a RoleDeleteResp. */
    class RoleDeleteResp implements IRoleDeleteResp {

        /**
         * Constructs a new RoleDeleteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleDeleteResp);

        /** RoleDeleteResp code. */
        public code: proto.ErrorCode;

        /** RoleDeleteResp roleId. */
        public roleId: (number|Long);

        /**
         * Creates a new RoleDeleteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleDeleteResp instance
         */
        public static create(properties?: proto.IRoleDeleteResp): proto.RoleDeleteResp;

        /**
         * Encodes the specified RoleDeleteResp message. Does not implicitly {@link proto.RoleDeleteResp.verify|verify} messages.
         * @param message RoleDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleDeleteResp message, length delimited. Does not implicitly {@link proto.RoleDeleteResp.verify|verify} messages.
         * @param message RoleDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleDeleteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleDeleteResp;

        /**
         * Decodes a RoleDeleteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleDeleteResp;

        /**
         * Verifies a RoleDeleteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleDeleteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleDeleteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleDeleteResp;

        /**
         * Creates a plain object from a RoleDeleteResp message. Also converts values to other types if specified.
         * @param message RoleDeleteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleDeleteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleDeleteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleDeleteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleRandomNameReq. */
    interface IRoleRandomNameReq {

        /** RoleRandomNameReq heroId */
        heroId?: (number|null);
    }

    /** Represents a RoleRandomNameReq. */
    class RoleRandomNameReq implements IRoleRandomNameReq {

        /**
         * Constructs a new RoleRandomNameReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleRandomNameReq);

        /** RoleRandomNameReq heroId. */
        public heroId: number;

        /**
         * Creates a new RoleRandomNameReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleRandomNameReq instance
         */
        public static create(properties?: proto.IRoleRandomNameReq): proto.RoleRandomNameReq;

        /**
         * Encodes the specified RoleRandomNameReq message. Does not implicitly {@link proto.RoleRandomNameReq.verify|verify} messages.
         * @param message RoleRandomNameReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleRandomNameReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleRandomNameReq message, length delimited. Does not implicitly {@link proto.RoleRandomNameReq.verify|verify} messages.
         * @param message RoleRandomNameReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleRandomNameReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleRandomNameReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleRandomNameReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleRandomNameReq;

        /**
         * Decodes a RoleRandomNameReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleRandomNameReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleRandomNameReq;

        /**
         * Verifies a RoleRandomNameReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleRandomNameReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleRandomNameReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleRandomNameReq;

        /**
         * Creates a plain object from a RoleRandomNameReq message. Also converts values to other types if specified.
         * @param message RoleRandomNameReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleRandomNameReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleRandomNameReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleRandomNameReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoleRandomNameResp. */
    interface IRoleRandomNameResp {

        /** RoleRandomNameResp nickname */
        nickname?: (string|null);
    }

    /** Represents a RoleRandomNameResp. */
    class RoleRandomNameResp implements IRoleRandomNameResp {

        /**
         * Constructs a new RoleRandomNameResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoleRandomNameResp);

        /** RoleRandomNameResp nickname. */
        public nickname: string;

        /**
         * Creates a new RoleRandomNameResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoleRandomNameResp instance
         */
        public static create(properties?: proto.IRoleRandomNameResp): proto.RoleRandomNameResp;

        /**
         * Encodes the specified RoleRandomNameResp message. Does not implicitly {@link proto.RoleRandomNameResp.verify|verify} messages.
         * @param message RoleRandomNameResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoleRandomNameResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoleRandomNameResp message, length delimited. Does not implicitly {@link proto.RoleRandomNameResp.verify|verify} messages.
         * @param message RoleRandomNameResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoleRandomNameResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoleRandomNameResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoleRandomNameResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoleRandomNameResp;

        /**
         * Decodes a RoleRandomNameResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoleRandomNameResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoleRandomNameResp;

        /**
         * Verifies a RoleRandomNameResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoleRandomNameResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoleRandomNameResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoleRandomNameResp;

        /**
         * Creates a plain object from a RoleRandomNameResp message. Also converts values to other types if specified.
         * @param message RoleRandomNameResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoleRandomNameResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoleRandomNameResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoleRandomNameResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerLoginReq. */
    interface IPlayerLoginReq {

        /** PlayerLoginReq roleId */
        roleId?: (number|Long|null);
    }

    /** Represents a PlayerLoginReq. */
    class PlayerLoginReq implements IPlayerLoginReq {

        /**
         * Constructs a new PlayerLoginReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerLoginReq);

        /** PlayerLoginReq roleId. */
        public roleId: (number|Long);

        /**
         * Creates a new PlayerLoginReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerLoginReq instance
         */
        public static create(properties?: proto.IPlayerLoginReq): proto.PlayerLoginReq;

        /**
         * Encodes the specified PlayerLoginReq message. Does not implicitly {@link proto.PlayerLoginReq.verify|verify} messages.
         * @param message PlayerLoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerLoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerLoginReq message, length delimited. Does not implicitly {@link proto.PlayerLoginReq.verify|verify} messages.
         * @param message PlayerLoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerLoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerLoginReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerLoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerLoginReq;

        /**
         * Decodes a PlayerLoginReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerLoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerLoginReq;

        /**
         * Verifies a PlayerLoginReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerLoginReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerLoginReq
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerLoginReq;

        /**
         * Creates a plain object from a PlayerLoginReq message. Also converts values to other types if specified.
         * @param message PlayerLoginReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerLoginReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerLoginReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerLoginReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerLoginResp. */
    interface IPlayerLoginResp {

        /** PlayerLoginResp code */
        code?: (proto.ErrorCode|null);

        /** PlayerLoginResp player */
        player?: (proto.IPlayerDetail|null);

        /** PlayerLoginResp sectorId */
        sectorId?: (number|null);

        /** PlayerLoginResp serverTime */
        serverTime?: (number|Long|null);
    }

    /** Represents a PlayerLoginResp. */
    class PlayerLoginResp implements IPlayerLoginResp {

        /**
         * Constructs a new PlayerLoginResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerLoginResp);

        /** PlayerLoginResp code. */
        public code: proto.ErrorCode;

        /** PlayerLoginResp player. */
        public player?: (proto.IPlayerDetail|null);

        /** PlayerLoginResp sectorId. */
        public sectorId: number;

        /** PlayerLoginResp serverTime. */
        public serverTime: (number|Long);

        /**
         * Creates a new PlayerLoginResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerLoginResp instance
         */
        public static create(properties?: proto.IPlayerLoginResp): proto.PlayerLoginResp;

        /**
         * Encodes the specified PlayerLoginResp message. Does not implicitly {@link proto.PlayerLoginResp.verify|verify} messages.
         * @param message PlayerLoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerLoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerLoginResp message, length delimited. Does not implicitly {@link proto.PlayerLoginResp.verify|verify} messages.
         * @param message PlayerLoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerLoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerLoginResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerLoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerLoginResp;

        /**
         * Decodes a PlayerLoginResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerLoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerLoginResp;

        /**
         * Verifies a PlayerLoginResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerLoginResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerLoginResp
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerLoginResp;

        /**
         * Creates a plain object from a PlayerLoginResp message. Also converts values to other types if specified.
         * @param message PlayerLoginResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerLoginResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerLoginResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerLoginResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TransferLoginReq. */
    interface ITransferLoginReq {

        /** TransferLoginReq transferToken */
        transferToken?: (string|null);

        /** TransferLoginReq roleId */
        roleId?: (number|Long|null);
    }

    /** Represents a TransferLoginReq. */
    class TransferLoginReq implements ITransferLoginReq {

        /**
         * Constructs a new TransferLoginReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITransferLoginReq);

        /** TransferLoginReq transferToken. */
        public transferToken: string;

        /** TransferLoginReq roleId. */
        public roleId: (number|Long);

        /**
         * Creates a new TransferLoginReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TransferLoginReq instance
         */
        public static create(properties?: proto.ITransferLoginReq): proto.TransferLoginReq;

        /**
         * Encodes the specified TransferLoginReq message. Does not implicitly {@link proto.TransferLoginReq.verify|verify} messages.
         * @param message TransferLoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITransferLoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TransferLoginReq message, length delimited. Does not implicitly {@link proto.TransferLoginReq.verify|verify} messages.
         * @param message TransferLoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITransferLoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TransferLoginReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TransferLoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TransferLoginReq;

        /**
         * Decodes a TransferLoginReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TransferLoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TransferLoginReq;

        /**
         * Verifies a TransferLoginReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TransferLoginReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TransferLoginReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TransferLoginReq;

        /**
         * Creates a plain object from a TransferLoginReq message. Also converts values to other types if specified.
         * @param message TransferLoginReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TransferLoginReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TransferLoginReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TransferLoginReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TransferLoginResp. */
    interface ITransferLoginResp {

        /** TransferLoginResp code */
        code?: (proto.ErrorCode|null);

        /** TransferLoginResp player */
        player?: (proto.IPlayerDetail|null);

        /** TransferLoginResp sectorId */
        sectorId?: (number|null);

        /** TransferLoginResp serverTime */
        serverTime?: (number|Long|null);

        /** TransferLoginResp isCrossServer */
        isCrossServer?: (boolean|null);
    }

    /** Represents a TransferLoginResp. */
    class TransferLoginResp implements ITransferLoginResp {

        /**
         * Constructs a new TransferLoginResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITransferLoginResp);

        /** TransferLoginResp code. */
        public code: proto.ErrorCode;

        /** TransferLoginResp player. */
        public player?: (proto.IPlayerDetail|null);

        /** TransferLoginResp sectorId. */
        public sectorId: number;

        /** TransferLoginResp serverTime. */
        public serverTime: (number|Long);

        /** TransferLoginResp isCrossServer. */
        public isCrossServer: boolean;

        /**
         * Creates a new TransferLoginResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TransferLoginResp instance
         */
        public static create(properties?: proto.ITransferLoginResp): proto.TransferLoginResp;

        /**
         * Encodes the specified TransferLoginResp message. Does not implicitly {@link proto.TransferLoginResp.verify|verify} messages.
         * @param message TransferLoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITransferLoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TransferLoginResp message, length delimited. Does not implicitly {@link proto.TransferLoginResp.verify|verify} messages.
         * @param message TransferLoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITransferLoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TransferLoginResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TransferLoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TransferLoginResp;

        /**
         * Decodes a TransferLoginResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TransferLoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TransferLoginResp;

        /**
         * Verifies a TransferLoginResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TransferLoginResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TransferLoginResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TransferLoginResp;

        /**
         * Creates a plain object from a TransferLoginResp message. Also converts values to other types if specified.
         * @param message TransferLoginResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TransferLoginResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TransferLoginResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TransferLoginResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a CrossTransferPush. */
    interface ICrossTransferPush {

        /** CrossTransferPush targetWsUrl */
        targetWsUrl?: (string|null);

        /** CrossTransferPush transferToken */
        transferToken?: (string|null);

        /** CrossTransferPush roleId */
        roleId?: (number|Long|null);

        /** CrossTransferPush targetNodeId */
        targetNodeId?: (number|null);

        /** CrossTransferPush targetMapId */
        targetMapId?: (number|null);

        /** CrossTransferPush targetLineId */
        targetLineId?: (number|null);

        /** CrossTransferPush isCross */
        isCross?: (boolean|null);
    }

    /** Represents a CrossTransferPush. */
    class CrossTransferPush implements ICrossTransferPush {

        /**
         * Constructs a new CrossTransferPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ICrossTransferPush);

        /** CrossTransferPush targetWsUrl. */
        public targetWsUrl: string;

        /** CrossTransferPush transferToken. */
        public transferToken: string;

        /** CrossTransferPush roleId. */
        public roleId: (number|Long);

        /** CrossTransferPush targetNodeId. */
        public targetNodeId: number;

        /** CrossTransferPush targetMapId. */
        public targetMapId: number;

        /** CrossTransferPush targetLineId. */
        public targetLineId: number;

        /** CrossTransferPush isCross. */
        public isCross: boolean;

        /**
         * Creates a new CrossTransferPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns CrossTransferPush instance
         */
        public static create(properties?: proto.ICrossTransferPush): proto.CrossTransferPush;

        /**
         * Encodes the specified CrossTransferPush message. Does not implicitly {@link proto.CrossTransferPush.verify|verify} messages.
         * @param message CrossTransferPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ICrossTransferPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified CrossTransferPush message, length delimited. Does not implicitly {@link proto.CrossTransferPush.verify|verify} messages.
         * @param message CrossTransferPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ICrossTransferPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a CrossTransferPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns CrossTransferPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.CrossTransferPush;

        /**
         * Decodes a CrossTransferPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns CrossTransferPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.CrossTransferPush;

        /**
         * Verifies a CrossTransferPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a CrossTransferPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns CrossTransferPush
         */
        public static fromObject(object: { [k: string]: any }): proto.CrossTransferPush;

        /**
         * Creates a plain object from a CrossTransferPush message. Also converts values to other types if specified.
         * @param message CrossTransferPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.CrossTransferPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this CrossTransferPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for CrossTransferPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a GameTimeSyncPush. */
    interface IGameTimeSyncPush {

        /** GameTimeSyncPush serverTime */
        serverTime?: (number|Long|null);
    }

    /** Represents a GameTimeSyncPush. */
    class GameTimeSyncPush implements IGameTimeSyncPush {

        /**
         * Constructs a new GameTimeSyncPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IGameTimeSyncPush);

        /** GameTimeSyncPush serverTime. */
        public serverTime: (number|Long);

        /**
         * Creates a new GameTimeSyncPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns GameTimeSyncPush instance
         */
        public static create(properties?: proto.IGameTimeSyncPush): proto.GameTimeSyncPush;

        /**
         * Encodes the specified GameTimeSyncPush message. Does not implicitly {@link proto.GameTimeSyncPush.verify|verify} messages.
         * @param message GameTimeSyncPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IGameTimeSyncPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified GameTimeSyncPush message, length delimited. Does not implicitly {@link proto.GameTimeSyncPush.verify|verify} messages.
         * @param message GameTimeSyncPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IGameTimeSyncPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a GameTimeSyncPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns GameTimeSyncPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.GameTimeSyncPush;

        /**
         * Decodes a GameTimeSyncPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns GameTimeSyncPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.GameTimeSyncPush;

        /**
         * Verifies a GameTimeSyncPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a GameTimeSyncPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns GameTimeSyncPush
         */
        public static fromObject(object: { [k: string]: any }): proto.GameTimeSyncPush;

        /**
         * Creates a plain object from a GameTimeSyncPush message. Also converts values to other types if specified.
         * @param message GameTimeSyncPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.GameTimeSyncPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this GameTimeSyncPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for GameTimeSyncPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of an AccountFailPush. */
    interface IAccountFailPush {

        /** AccountFailPush code */
        code?: (proto.ErrorCode|null);

        /** AccountFailPush message */
        message?: (string|null);
    }

    /** Represents an AccountFailPush. */
    class AccountFailPush implements IAccountFailPush {

        /**
         * Constructs a new AccountFailPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IAccountFailPush);

        /** AccountFailPush code. */
        public code: proto.ErrorCode;

        /** AccountFailPush message. */
        public message: string;

        /**
         * Creates a new AccountFailPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns AccountFailPush instance
         */
        public static create(properties?: proto.IAccountFailPush): proto.AccountFailPush;

        /**
         * Encodes the specified AccountFailPush message. Does not implicitly {@link proto.AccountFailPush.verify|verify} messages.
         * @param message AccountFailPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IAccountFailPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified AccountFailPush message, length delimited. Does not implicitly {@link proto.AccountFailPush.verify|verify} messages.
         * @param message AccountFailPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IAccountFailPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an AccountFailPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns AccountFailPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.AccountFailPush;

        /**
         * Decodes an AccountFailPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns AccountFailPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.AccountFailPush;

        /**
         * Verifies an AccountFailPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an AccountFailPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns AccountFailPush
         */
        public static fromObject(object: { [k: string]: any }): proto.AccountFailPush;

        /**
         * Creates a plain object from an AccountFailPush message. Also converts values to other types if specified.
         * @param message AccountFailPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.AccountFailPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this AccountFailPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for AccountFailPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of an AccountLogoutPush. */
    interface IAccountLogoutPush {

        /** AccountLogoutPush reason */
        reason?: (proto.LogoutReason|null);

        /** AccountLogoutPush message */
        message?: (string|null);
    }

    /** Represents an AccountLogoutPush. */
    class AccountLogoutPush implements IAccountLogoutPush {

        /**
         * Constructs a new AccountLogoutPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IAccountLogoutPush);

        /** AccountLogoutPush reason. */
        public reason: proto.LogoutReason;

        /** AccountLogoutPush message. */
        public message: string;

        /**
         * Creates a new AccountLogoutPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns AccountLogoutPush instance
         */
        public static create(properties?: proto.IAccountLogoutPush): proto.AccountLogoutPush;

        /**
         * Encodes the specified AccountLogoutPush message. Does not implicitly {@link proto.AccountLogoutPush.verify|verify} messages.
         * @param message AccountLogoutPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IAccountLogoutPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified AccountLogoutPush message, length delimited. Does not implicitly {@link proto.AccountLogoutPush.verify|verify} messages.
         * @param message AccountLogoutPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IAccountLogoutPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an AccountLogoutPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns AccountLogoutPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.AccountLogoutPush;

        /**
         * Decodes an AccountLogoutPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns AccountLogoutPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.AccountLogoutPush;

        /**
         * Verifies an AccountLogoutPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an AccountLogoutPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns AccountLogoutPush
         */
        public static fromObject(object: { [k: string]: any }): proto.AccountLogoutPush;

        /**
         * Creates a plain object from an AccountLogoutPush message. Also converts values to other types if specified.
         * @param message AccountLogoutPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.AccountLogoutPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this AccountLogoutPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for AccountLogoutPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerLoginFinishPush. */
    interface IPlayerLoginFinishPush {

        /** PlayerLoginFinishPush roleId */
        roleId?: (number|Long|null);

        /** PlayerLoginFinishPush mapId */
        mapId?: (number|null);

        /** PlayerLoginFinishPush mapIndex */
        mapIndex?: (number|Long|null);

        /** PlayerLoginFinishPush isCrossMap */
        isCrossMap?: (boolean|null);

        /** PlayerLoginFinishPush lineId */
        lineId?: (number|null);
    }

    /** Represents a PlayerLoginFinishPush. */
    class PlayerLoginFinishPush implements IPlayerLoginFinishPush {

        /**
         * Constructs a new PlayerLoginFinishPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerLoginFinishPush);

        /** PlayerLoginFinishPush roleId. */
        public roleId: (number|Long);

        /** PlayerLoginFinishPush mapId. */
        public mapId: number;

        /** PlayerLoginFinishPush mapIndex. */
        public mapIndex: (number|Long);

        /** PlayerLoginFinishPush isCrossMap. */
        public isCrossMap: boolean;

        /** PlayerLoginFinishPush lineId. */
        public lineId: number;

        /**
         * Creates a new PlayerLoginFinishPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerLoginFinishPush instance
         */
        public static create(properties?: proto.IPlayerLoginFinishPush): proto.PlayerLoginFinishPush;

        /**
         * Encodes the specified PlayerLoginFinishPush message. Does not implicitly {@link proto.PlayerLoginFinishPush.verify|verify} messages.
         * @param message PlayerLoginFinishPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerLoginFinishPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerLoginFinishPush message, length delimited. Does not implicitly {@link proto.PlayerLoginFinishPush.verify|verify} messages.
         * @param message PlayerLoginFinishPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerLoginFinishPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerLoginFinishPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerLoginFinishPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerLoginFinishPush;

        /**
         * Decodes a PlayerLoginFinishPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerLoginFinishPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerLoginFinishPush;

        /**
         * Verifies a PlayerLoginFinishPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerLoginFinishPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerLoginFinishPush
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerLoginFinishPush;

        /**
         * Creates a plain object from a PlayerLoginFinishPush message. Also converts values to other types if specified.
         * @param message PlayerLoginFinishPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerLoginFinishPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerLoginFinishPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerLoginFinishPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerDayChangedPush. */
    interface IPlayerDayChangedPush {

        /** PlayerDayChangedPush serverTime */
        serverTime?: (number|Long|null);

        /** PlayerDayChangedPush player */
        player?: (proto.IPlayerDetail|null);
    }

    /** Represents a PlayerDayChangedPush. */
    class PlayerDayChangedPush implements IPlayerDayChangedPush {

        /**
         * Constructs a new PlayerDayChangedPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerDayChangedPush);

        /** PlayerDayChangedPush serverTime. */
        public serverTime: (number|Long);

        /** PlayerDayChangedPush player. */
        public player?: (proto.IPlayerDetail|null);

        /**
         * Creates a new PlayerDayChangedPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerDayChangedPush instance
         */
        public static create(properties?: proto.IPlayerDayChangedPush): proto.PlayerDayChangedPush;

        /**
         * Encodes the specified PlayerDayChangedPush message. Does not implicitly {@link proto.PlayerDayChangedPush.verify|verify} messages.
         * @param message PlayerDayChangedPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerDayChangedPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerDayChangedPush message, length delimited. Does not implicitly {@link proto.PlayerDayChangedPush.verify|verify} messages.
         * @param message PlayerDayChangedPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerDayChangedPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerDayChangedPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerDayChangedPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerDayChangedPush;

        /**
         * Decodes a PlayerDayChangedPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerDayChangedPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerDayChangedPush;

        /**
         * Verifies a PlayerDayChangedPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerDayChangedPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerDayChangedPush
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerDayChangedPush;

        /**
         * Creates a plain object from a PlayerDayChangedPush message. Also converts values to other types if specified.
         * @param message PlayerDayChangedPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerDayChangedPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerDayChangedPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerDayChangedPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerInfoPush. */
    interface IPlayerInfoPush {

        /** PlayerInfoPush player */
        player?: (proto.IPlayerDetail|null);
    }

    /** Represents a PlayerInfoPush. */
    class PlayerInfoPush implements IPlayerInfoPush {

        /**
         * Constructs a new PlayerInfoPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerInfoPush);

        /** PlayerInfoPush player. */
        public player?: (proto.IPlayerDetail|null);

        /**
         * Creates a new PlayerInfoPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerInfoPush instance
         */
        public static create(properties?: proto.IPlayerInfoPush): proto.PlayerInfoPush;

        /**
         * Encodes the specified PlayerInfoPush message. Does not implicitly {@link proto.PlayerInfoPush.verify|verify} messages.
         * @param message PlayerInfoPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerInfoPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerInfoPush message, length delimited. Does not implicitly {@link proto.PlayerInfoPush.verify|verify} messages.
         * @param message PlayerInfoPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerInfoPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerInfoPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerInfoPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerInfoPush;

        /**
         * Decodes a PlayerInfoPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerInfoPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerInfoPush;

        /**
         * Verifies a PlayerInfoPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerInfoPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerInfoPush
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerInfoPush;

        /**
         * Creates a plain object from a PlayerInfoPush message. Also converts values to other types if specified.
         * @param message PlayerInfoPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerInfoPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerInfoPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerInfoPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** LogoutReason enum. */
    enum LogoutReason {
        LogoutNormal = 0,
        LogoutOtherLogin = 1,
        LogoutServerShutdown = 2,
        LogoutTimeout = 3
    }

    /** Properties of a MapEnterReq. */
    interface IMapEnterReq {
    }

    /** Represents a MapEnterReq. */
    class MapEnterReq implements IMapEnterReq {

        /**
         * Constructs a new MapEnterReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapEnterReq);

        /**
         * Creates a new MapEnterReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapEnterReq instance
         */
        public static create(properties?: proto.IMapEnterReq): proto.MapEnterReq;

        /**
         * Encodes the specified MapEnterReq message. Does not implicitly {@link proto.MapEnterReq.verify|verify} messages.
         * @param message MapEnterReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapEnterReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapEnterReq message, length delimited. Does not implicitly {@link proto.MapEnterReq.verify|verify} messages.
         * @param message MapEnterReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapEnterReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapEnterReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapEnterReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapEnterReq;

        /**
         * Decodes a MapEnterReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapEnterReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapEnterReq;

        /**
         * Verifies a MapEnterReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapEnterReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapEnterReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapEnterReq;

        /**
         * Creates a plain object from a MapEnterReq message. Also converts values to other types if specified.
         * @param message MapEnterReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapEnterReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapEnterReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapEnterReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapEnterResp. */
    interface IMapEnterResp {

        /** MapEnterResp code */
        code?: (proto.ErrorCode|null);

        /** MapEnterResp mapId */
        mapId?: (number|null);

        /** MapEnterResp mapIndex */
        mapIndex?: (number|Long|null);

        /** MapEnterResp isCross */
        isCross?: (boolean|null);

        /** MapEnterResp meEntityId */
        meEntityId?: (number|null);

        /** MapEnterResp hp */
        hp?: (number|null);

        /** MapEnterResp hpMax */
        hpMax?: (number|null);

        /** MapEnterResp mp */
        mp?: (number|null);

        /** MapEnterResp mpMax */
        mpMax?: (number|null);

        /** MapEnterResp entities */
        entities?: (proto.IMapEntity[]|null);

        /** MapEnterResp bossStatus */
        bossStatus?: (proto.IMapBossStatusPush|null);

        /** MapEnterResp lineId */
        lineId?: (number|null);
    }

    /** Represents a MapEnterResp. */
    class MapEnterResp implements IMapEnterResp {

        /**
         * Constructs a new MapEnterResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapEnterResp);

        /** MapEnterResp code. */
        public code: proto.ErrorCode;

        /** MapEnterResp mapId. */
        public mapId: number;

        /** MapEnterResp mapIndex. */
        public mapIndex: (number|Long);

        /** MapEnterResp isCross. */
        public isCross: boolean;

        /** MapEnterResp meEntityId. */
        public meEntityId: number;

        /** MapEnterResp hp. */
        public hp: number;

        /** MapEnterResp hpMax. */
        public hpMax: number;

        /** MapEnterResp mp. */
        public mp: number;

        /** MapEnterResp mpMax. */
        public mpMax: number;

        /** MapEnterResp entities. */
        public entities: proto.IMapEntity[];

        /** MapEnterResp bossStatus. */
        public bossStatus?: (proto.IMapBossStatusPush|null);

        /** MapEnterResp lineId. */
        public lineId: number;

        /**
         * Creates a new MapEnterResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapEnterResp instance
         */
        public static create(properties?: proto.IMapEnterResp): proto.MapEnterResp;

        /**
         * Encodes the specified MapEnterResp message. Does not implicitly {@link proto.MapEnterResp.verify|verify} messages.
         * @param message MapEnterResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapEnterResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapEnterResp message, length delimited. Does not implicitly {@link proto.MapEnterResp.verify|verify} messages.
         * @param message MapEnterResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapEnterResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapEnterResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapEnterResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapEnterResp;

        /**
         * Decodes a MapEnterResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapEnterResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapEnterResp;

        /**
         * Verifies a MapEnterResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapEnterResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapEnterResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapEnterResp;

        /**
         * Creates a plain object from a MapEnterResp message. Also converts values to other types if specified.
         * @param message MapEnterResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapEnterResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapEnterResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapEnterResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapMoveReq. */
    interface IMapMoveReq {

        /** MapMoveReq x */
        x?: (number|null);

        /** MapMoveReq y */
        y?: (number|null);

        /** MapMoveReq path */
        path?: (proto.IMapPoint[]|null);
    }

    /** Represents a MapMoveReq. */
    class MapMoveReq implements IMapMoveReq {

        /**
         * Constructs a new MapMoveReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapMoveReq);

        /** MapMoveReq x. */
        public x: number;

        /** MapMoveReq y. */
        public y: number;

        /** MapMoveReq path. */
        public path: proto.IMapPoint[];

        /**
         * Creates a new MapMoveReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapMoveReq instance
         */
        public static create(properties?: proto.IMapMoveReq): proto.MapMoveReq;

        /**
         * Encodes the specified MapMoveReq message. Does not implicitly {@link proto.MapMoveReq.verify|verify} messages.
         * @param message MapMoveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapMoveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapMoveReq message, length delimited. Does not implicitly {@link proto.MapMoveReq.verify|verify} messages.
         * @param message MapMoveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapMoveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapMoveReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapMoveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapMoveReq;

        /**
         * Decodes a MapMoveReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapMoveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapMoveReq;

        /**
         * Verifies a MapMoveReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapMoveReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapMoveReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapMoveReq;

        /**
         * Creates a plain object from a MapMoveReq message. Also converts values to other types if specified.
         * @param message MapMoveReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapMoveReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapMoveReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapMoveReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapMoveResp. */
    interface IMapMoveResp {

        /** MapMoveResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a MapMoveResp. */
    class MapMoveResp implements IMapMoveResp {

        /**
         * Constructs a new MapMoveResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapMoveResp);

        /** MapMoveResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new MapMoveResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapMoveResp instance
         */
        public static create(properties?: proto.IMapMoveResp): proto.MapMoveResp;

        /**
         * Encodes the specified MapMoveResp message. Does not implicitly {@link proto.MapMoveResp.verify|verify} messages.
         * @param message MapMoveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapMoveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapMoveResp message, length delimited. Does not implicitly {@link proto.MapMoveResp.verify|verify} messages.
         * @param message MapMoveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapMoveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapMoveResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapMoveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapMoveResp;

        /**
         * Decodes a MapMoveResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapMoveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapMoveResp;

        /**
         * Verifies a MapMoveResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapMoveResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapMoveResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapMoveResp;

        /**
         * Creates a plain object from a MapMoveResp message. Also converts values to other types if specified.
         * @param message MapMoveResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapMoveResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapMoveResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapMoveResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapUseSkillReq. */
    interface IMapUseSkillReq {

        /** MapUseSkillReq skillId */
        skillId?: (number|null);

        /** MapUseSkillReq targetEntityId */
        targetEntityId?: (number|null);

        /** MapUseSkillReq x */
        x?: (number|null);

        /** MapUseSkillReq y */
        y?: (number|null);
    }

    /** Represents a MapUseSkillReq. */
    class MapUseSkillReq implements IMapUseSkillReq {

        /**
         * Constructs a new MapUseSkillReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapUseSkillReq);

        /** MapUseSkillReq skillId. */
        public skillId: number;

        /** MapUseSkillReq targetEntityId. */
        public targetEntityId: number;

        /** MapUseSkillReq x. */
        public x: number;

        /** MapUseSkillReq y. */
        public y: number;

        /**
         * Creates a new MapUseSkillReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapUseSkillReq instance
         */
        public static create(properties?: proto.IMapUseSkillReq): proto.MapUseSkillReq;

        /**
         * Encodes the specified MapUseSkillReq message. Does not implicitly {@link proto.MapUseSkillReq.verify|verify} messages.
         * @param message MapUseSkillReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapUseSkillReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapUseSkillReq message, length delimited. Does not implicitly {@link proto.MapUseSkillReq.verify|verify} messages.
         * @param message MapUseSkillReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapUseSkillReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapUseSkillReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapUseSkillReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapUseSkillReq;

        /**
         * Decodes a MapUseSkillReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapUseSkillReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapUseSkillReq;

        /**
         * Verifies a MapUseSkillReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapUseSkillReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapUseSkillReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapUseSkillReq;

        /**
         * Creates a plain object from a MapUseSkillReq message. Also converts values to other types if specified.
         * @param message MapUseSkillReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapUseSkillReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapUseSkillReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapUseSkillReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapUseSkillResp. */
    interface IMapUseSkillResp {

        /** MapUseSkillResp code */
        code?: (proto.ErrorCode|null);

        /** MapUseSkillResp cdEndMillis */
        cdEndMillis?: (number|Long|null);

        /** MapUseSkillResp chargesLeft */
        chargesLeft?: (number|null);

        /** MapUseSkillResp chargeRecoverEndMillis */
        chargeRecoverEndMillis?: (number|Long|null);

        /** MapUseSkillResp comboNextSkillId */
        comboNextSkillId?: (number|null);

        /** MapUseSkillResp comboExpireAtMillis */
        comboExpireAtMillis?: (number|Long|null);

        /** MapUseSkillResp skillId */
        skillId?: (number|null);

        /** MapUseSkillResp castSkillId */
        castSkillId?: (number|null);
    }

    /** Represents a MapUseSkillResp. */
    class MapUseSkillResp implements IMapUseSkillResp {

        /**
         * Constructs a new MapUseSkillResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapUseSkillResp);

        /** MapUseSkillResp code. */
        public code: proto.ErrorCode;

        /** MapUseSkillResp cdEndMillis. */
        public cdEndMillis: (number|Long);

        /** MapUseSkillResp chargesLeft. */
        public chargesLeft: number;

        /** MapUseSkillResp chargeRecoverEndMillis. */
        public chargeRecoverEndMillis: (number|Long);

        /** MapUseSkillResp comboNextSkillId. */
        public comboNextSkillId: number;

        /** MapUseSkillResp comboExpireAtMillis. */
        public comboExpireAtMillis: (number|Long);

        /** MapUseSkillResp skillId. */
        public skillId: number;

        /** MapUseSkillResp castSkillId. */
        public castSkillId: number;

        /**
         * Creates a new MapUseSkillResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapUseSkillResp instance
         */
        public static create(properties?: proto.IMapUseSkillResp): proto.MapUseSkillResp;

        /**
         * Encodes the specified MapUseSkillResp message. Does not implicitly {@link proto.MapUseSkillResp.verify|verify} messages.
         * @param message MapUseSkillResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapUseSkillResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapUseSkillResp message, length delimited. Does not implicitly {@link proto.MapUseSkillResp.verify|verify} messages.
         * @param message MapUseSkillResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapUseSkillResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapUseSkillResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapUseSkillResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapUseSkillResp;

        /**
         * Decodes a MapUseSkillResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapUseSkillResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapUseSkillResp;

        /**
         * Verifies a MapUseSkillResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapUseSkillResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapUseSkillResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapUseSkillResp;

        /**
         * Creates a plain object from a MapUseSkillResp message. Also converts values to other types if specified.
         * @param message MapUseSkillResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapUseSkillResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapUseSkillResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapUseSkillResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapInterruptSkillReq. */
    interface IMapInterruptSkillReq {
    }

    /** Represents a MapInterruptSkillReq. */
    class MapInterruptSkillReq implements IMapInterruptSkillReq {

        /**
         * Constructs a new MapInterruptSkillReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapInterruptSkillReq);

        /**
         * Creates a new MapInterruptSkillReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapInterruptSkillReq instance
         */
        public static create(properties?: proto.IMapInterruptSkillReq): proto.MapInterruptSkillReq;

        /**
         * Encodes the specified MapInterruptSkillReq message. Does not implicitly {@link proto.MapInterruptSkillReq.verify|verify} messages.
         * @param message MapInterruptSkillReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapInterruptSkillReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapInterruptSkillReq message, length delimited. Does not implicitly {@link proto.MapInterruptSkillReq.verify|verify} messages.
         * @param message MapInterruptSkillReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapInterruptSkillReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapInterruptSkillReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapInterruptSkillReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapInterruptSkillReq;

        /**
         * Decodes a MapInterruptSkillReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapInterruptSkillReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapInterruptSkillReq;

        /**
         * Verifies a MapInterruptSkillReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapInterruptSkillReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapInterruptSkillReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapInterruptSkillReq;

        /**
         * Creates a plain object from a MapInterruptSkillReq message. Also converts values to other types if specified.
         * @param message MapInterruptSkillReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapInterruptSkillReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapInterruptSkillReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapInterruptSkillReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapInterruptSkillResp. */
    interface IMapInterruptSkillResp {

        /** MapInterruptSkillResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a MapInterruptSkillResp. */
    class MapInterruptSkillResp implements IMapInterruptSkillResp {

        /**
         * Constructs a new MapInterruptSkillResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapInterruptSkillResp);

        /** MapInterruptSkillResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new MapInterruptSkillResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapInterruptSkillResp instance
         */
        public static create(properties?: proto.IMapInterruptSkillResp): proto.MapInterruptSkillResp;

        /**
         * Encodes the specified MapInterruptSkillResp message. Does not implicitly {@link proto.MapInterruptSkillResp.verify|verify} messages.
         * @param message MapInterruptSkillResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapInterruptSkillResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapInterruptSkillResp message, length delimited. Does not implicitly {@link proto.MapInterruptSkillResp.verify|verify} messages.
         * @param message MapInterruptSkillResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapInterruptSkillResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapInterruptSkillResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapInterruptSkillResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapInterruptSkillResp;

        /**
         * Decodes a MapInterruptSkillResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapInterruptSkillResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapInterruptSkillResp;

        /**
         * Verifies a MapInterruptSkillResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapInterruptSkillResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapInterruptSkillResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapInterruptSkillResp;

        /**
         * Creates a plain object from a MapInterruptSkillResp message. Also converts values to other types if specified.
         * @param message MapInterruptSkillResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapInterruptSkillResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapInterruptSkillResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapInterruptSkillResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapChangeMapReq. */
    interface IMapChangeMapReq {

        /** MapChangeMapReq doorId */
        doorId?: (number|null);
    }

    /** Represents a MapChangeMapReq. */
    class MapChangeMapReq implements IMapChangeMapReq {

        /**
         * Constructs a new MapChangeMapReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapChangeMapReq);

        /** MapChangeMapReq doorId. */
        public doorId: number;

        /**
         * Creates a new MapChangeMapReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapChangeMapReq instance
         */
        public static create(properties?: proto.IMapChangeMapReq): proto.MapChangeMapReq;

        /**
         * Encodes the specified MapChangeMapReq message. Does not implicitly {@link proto.MapChangeMapReq.verify|verify} messages.
         * @param message MapChangeMapReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapChangeMapReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapChangeMapReq message, length delimited. Does not implicitly {@link proto.MapChangeMapReq.verify|verify} messages.
         * @param message MapChangeMapReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapChangeMapReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapChangeMapReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapChangeMapReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapChangeMapReq;

        /**
         * Decodes a MapChangeMapReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapChangeMapReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapChangeMapReq;

        /**
         * Verifies a MapChangeMapReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapChangeMapReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapChangeMapReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapChangeMapReq;

        /**
         * Creates a plain object from a MapChangeMapReq message. Also converts values to other types if specified.
         * @param message MapChangeMapReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapChangeMapReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapChangeMapReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapChangeMapReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapChangeMapResp. */
    interface IMapChangeMapResp {

        /** MapChangeMapResp code */
        code?: (proto.ErrorCode|null);

        /** MapChangeMapResp mapId */
        mapId?: (number|null);

        /** MapChangeMapResp isCross */
        isCross?: (boolean|null);

        /** MapChangeMapResp lineId */
        lineId?: (number|null);
    }

    /** Represents a MapChangeMapResp. */
    class MapChangeMapResp implements IMapChangeMapResp {

        /**
         * Constructs a new MapChangeMapResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapChangeMapResp);

        /** MapChangeMapResp code. */
        public code: proto.ErrorCode;

        /** MapChangeMapResp mapId. */
        public mapId: number;

        /** MapChangeMapResp isCross. */
        public isCross: boolean;

        /** MapChangeMapResp lineId. */
        public lineId: number;

        /**
         * Creates a new MapChangeMapResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapChangeMapResp instance
         */
        public static create(properties?: proto.IMapChangeMapResp): proto.MapChangeMapResp;

        /**
         * Encodes the specified MapChangeMapResp message. Does not implicitly {@link proto.MapChangeMapResp.verify|verify} messages.
         * @param message MapChangeMapResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapChangeMapResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapChangeMapResp message, length delimited. Does not implicitly {@link proto.MapChangeMapResp.verify|verify} messages.
         * @param message MapChangeMapResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapChangeMapResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapChangeMapResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapChangeMapResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapChangeMapResp;

        /**
         * Decodes a MapChangeMapResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapChangeMapResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapChangeMapResp;

        /**
         * Verifies a MapChangeMapResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapChangeMapResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapChangeMapResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapChangeMapResp;

        /**
         * Creates a plain object from a MapChangeMapResp message. Also converts values to other types if specified.
         * @param message MapChangeMapResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapChangeMapResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapChangeMapResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapChangeMapResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapPickItemReq. */
    interface IMapPickItemReq {

        /** MapPickItemReq entityId */
        entityId?: (number|null);
    }

    /** Represents a MapPickItemReq. */
    class MapPickItemReq implements IMapPickItemReq {

        /**
         * Constructs a new MapPickItemReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapPickItemReq);

        /** MapPickItemReq entityId. */
        public entityId: number;

        /**
         * Creates a new MapPickItemReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapPickItemReq instance
         */
        public static create(properties?: proto.IMapPickItemReq): proto.MapPickItemReq;

        /**
         * Encodes the specified MapPickItemReq message. Does not implicitly {@link proto.MapPickItemReq.verify|verify} messages.
         * @param message MapPickItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapPickItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapPickItemReq message, length delimited. Does not implicitly {@link proto.MapPickItemReq.verify|verify} messages.
         * @param message MapPickItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapPickItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapPickItemReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapPickItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapPickItemReq;

        /**
         * Decodes a MapPickItemReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapPickItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapPickItemReq;

        /**
         * Verifies a MapPickItemReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapPickItemReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapPickItemReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapPickItemReq;

        /**
         * Creates a plain object from a MapPickItemReq message. Also converts values to other types if specified.
         * @param message MapPickItemReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapPickItemReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapPickItemReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapPickItemReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapPickItemResp. */
    interface IMapPickItemResp {

        /** MapPickItemResp code */
        code?: (proto.ErrorCode|null);

        /** MapPickItemResp itemId */
        itemId?: (number|null);

        /** MapPickItemResp num */
        num?: (number|null);
    }

    /** Represents a MapPickItemResp. */
    class MapPickItemResp implements IMapPickItemResp {

        /**
         * Constructs a new MapPickItemResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapPickItemResp);

        /** MapPickItemResp code. */
        public code: proto.ErrorCode;

        /** MapPickItemResp itemId. */
        public itemId: number;

        /** MapPickItemResp num. */
        public num: number;

        /**
         * Creates a new MapPickItemResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapPickItemResp instance
         */
        public static create(properties?: proto.IMapPickItemResp): proto.MapPickItemResp;

        /**
         * Encodes the specified MapPickItemResp message. Does not implicitly {@link proto.MapPickItemResp.verify|verify} messages.
         * @param message MapPickItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapPickItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapPickItemResp message, length delimited. Does not implicitly {@link proto.MapPickItemResp.verify|verify} messages.
         * @param message MapPickItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapPickItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapPickItemResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapPickItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapPickItemResp;

        /**
         * Decodes a MapPickItemResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapPickItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapPickItemResp;

        /**
         * Verifies a MapPickItemResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapPickItemResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapPickItemResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapPickItemResp;

        /**
         * Creates a plain object from a MapPickItemResp message. Also converts values to other types if specified.
         * @param message MapPickItemResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapPickItemResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapPickItemResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapPickItemResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapInspectPlayerReq. */
    interface IMapInspectPlayerReq {

        /** MapInspectPlayerReq entityId */
        entityId?: (number|null);
    }

    /** Represents a MapInspectPlayerReq. */
    class MapInspectPlayerReq implements IMapInspectPlayerReq {

        /**
         * Constructs a new MapInspectPlayerReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapInspectPlayerReq);

        /** MapInspectPlayerReq entityId. */
        public entityId: number;

        /**
         * Creates a new MapInspectPlayerReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapInspectPlayerReq instance
         */
        public static create(properties?: proto.IMapInspectPlayerReq): proto.MapInspectPlayerReq;

        /**
         * Encodes the specified MapInspectPlayerReq message. Does not implicitly {@link proto.MapInspectPlayerReq.verify|verify} messages.
         * @param message MapInspectPlayerReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapInspectPlayerReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapInspectPlayerReq message, length delimited. Does not implicitly {@link proto.MapInspectPlayerReq.verify|verify} messages.
         * @param message MapInspectPlayerReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapInspectPlayerReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapInspectPlayerReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapInspectPlayerReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapInspectPlayerReq;

        /**
         * Decodes a MapInspectPlayerReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapInspectPlayerReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapInspectPlayerReq;

        /**
         * Verifies a MapInspectPlayerReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapInspectPlayerReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapInspectPlayerReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapInspectPlayerReq;

        /**
         * Creates a plain object from a MapInspectPlayerReq message. Also converts values to other types if specified.
         * @param message MapInspectPlayerReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapInspectPlayerReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapInspectPlayerReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapInspectPlayerReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapInspectPlayerResp. */
    interface IMapInspectPlayerResp {

        /** MapInspectPlayerResp code */
        code?: (proto.ErrorCode|null);

        /** MapInspectPlayerResp roleId */
        roleId?: (number|Long|null);

        /** MapInspectPlayerResp sectorId */
        sectorId?: (number|null);

        /** MapInspectPlayerResp sectorName */
        sectorName?: (string|null);

        /** MapInspectPlayerResp nickname */
        nickname?: (string|null);

        /** MapInspectPlayerResp heroId */
        heroId?: (number|null);

        /** MapInspectPlayerResp level */
        level?: (number|null);

        /** MapInspectPlayerResp power */
        power?: (number|null);

        /** MapInspectPlayerResp equippedTitleId */
        equippedTitleId?: (number|null);

        /** MapInspectPlayerResp equip */
        equip?: (proto.IEquipSlots|null);
    }

    /** Represents a MapInspectPlayerResp. */
    class MapInspectPlayerResp implements IMapInspectPlayerResp {

        /**
         * Constructs a new MapInspectPlayerResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapInspectPlayerResp);

        /** MapInspectPlayerResp code. */
        public code: proto.ErrorCode;

        /** MapInspectPlayerResp roleId. */
        public roleId: (number|Long);

        /** MapInspectPlayerResp sectorId. */
        public sectorId: number;

        /** MapInspectPlayerResp sectorName. */
        public sectorName: string;

        /** MapInspectPlayerResp nickname. */
        public nickname: string;

        /** MapInspectPlayerResp heroId. */
        public heroId: number;

        /** MapInspectPlayerResp level. */
        public level: number;

        /** MapInspectPlayerResp power. */
        public power: number;

        /** MapInspectPlayerResp equippedTitleId. */
        public equippedTitleId: number;

        /** MapInspectPlayerResp equip. */
        public equip?: (proto.IEquipSlots|null);

        /**
         * Creates a new MapInspectPlayerResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapInspectPlayerResp instance
         */
        public static create(properties?: proto.IMapInspectPlayerResp): proto.MapInspectPlayerResp;

        /**
         * Encodes the specified MapInspectPlayerResp message. Does not implicitly {@link proto.MapInspectPlayerResp.verify|verify} messages.
         * @param message MapInspectPlayerResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapInspectPlayerResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapInspectPlayerResp message, length delimited. Does not implicitly {@link proto.MapInspectPlayerResp.verify|verify} messages.
         * @param message MapInspectPlayerResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapInspectPlayerResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapInspectPlayerResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapInspectPlayerResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapInspectPlayerResp;

        /**
         * Decodes a MapInspectPlayerResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapInspectPlayerResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapInspectPlayerResp;

        /**
         * Verifies a MapInspectPlayerResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapInspectPlayerResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapInspectPlayerResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapInspectPlayerResp;

        /**
         * Creates a plain object from a MapInspectPlayerResp message. Also converts values to other types if specified.
         * @param message MapInspectPlayerResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapInspectPlayerResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapInspectPlayerResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapInspectPlayerResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapCopyMatchStartReq. */
    interface IMapCopyMatchStartReq {

        /** MapCopyMatchStartReq doorId */
        doorId?: (number|null);
    }

    /** Represents a MapCopyMatchStartReq. */
    class MapCopyMatchStartReq implements IMapCopyMatchStartReq {

        /**
         * Constructs a new MapCopyMatchStartReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapCopyMatchStartReq);

        /** MapCopyMatchStartReq doorId. */
        public doorId: number;

        /**
         * Creates a new MapCopyMatchStartReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapCopyMatchStartReq instance
         */
        public static create(properties?: proto.IMapCopyMatchStartReq): proto.MapCopyMatchStartReq;

        /**
         * Encodes the specified MapCopyMatchStartReq message. Does not implicitly {@link proto.MapCopyMatchStartReq.verify|verify} messages.
         * @param message MapCopyMatchStartReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapCopyMatchStartReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapCopyMatchStartReq message, length delimited. Does not implicitly {@link proto.MapCopyMatchStartReq.verify|verify} messages.
         * @param message MapCopyMatchStartReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapCopyMatchStartReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapCopyMatchStartReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapCopyMatchStartReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapCopyMatchStartReq;

        /**
         * Decodes a MapCopyMatchStartReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapCopyMatchStartReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapCopyMatchStartReq;

        /**
         * Verifies a MapCopyMatchStartReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapCopyMatchStartReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapCopyMatchStartReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapCopyMatchStartReq;

        /**
         * Creates a plain object from a MapCopyMatchStartReq message. Also converts values to other types if specified.
         * @param message MapCopyMatchStartReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapCopyMatchStartReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapCopyMatchStartReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapCopyMatchStartReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapCopyMatchStartResp. */
    interface IMapCopyMatchStartResp {

        /** MapCopyMatchStartResp code */
        code?: (proto.ErrorCode|null);

        /** MapCopyMatchStartResp doorId */
        doorId?: (number|null);
    }

    /** Represents a MapCopyMatchStartResp. */
    class MapCopyMatchStartResp implements IMapCopyMatchStartResp {

        /**
         * Constructs a new MapCopyMatchStartResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapCopyMatchStartResp);

        /** MapCopyMatchStartResp code. */
        public code: proto.ErrorCode;

        /** MapCopyMatchStartResp doorId. */
        public doorId: number;

        /**
         * Creates a new MapCopyMatchStartResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapCopyMatchStartResp instance
         */
        public static create(properties?: proto.IMapCopyMatchStartResp): proto.MapCopyMatchStartResp;

        /**
         * Encodes the specified MapCopyMatchStartResp message. Does not implicitly {@link proto.MapCopyMatchStartResp.verify|verify} messages.
         * @param message MapCopyMatchStartResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapCopyMatchStartResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapCopyMatchStartResp message, length delimited. Does not implicitly {@link proto.MapCopyMatchStartResp.verify|verify} messages.
         * @param message MapCopyMatchStartResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapCopyMatchStartResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapCopyMatchStartResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapCopyMatchStartResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapCopyMatchStartResp;

        /**
         * Decodes a MapCopyMatchStartResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapCopyMatchStartResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapCopyMatchStartResp;

        /**
         * Verifies a MapCopyMatchStartResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapCopyMatchStartResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapCopyMatchStartResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapCopyMatchStartResp;

        /**
         * Creates a plain object from a MapCopyMatchStartResp message. Also converts values to other types if specified.
         * @param message MapCopyMatchStartResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapCopyMatchStartResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapCopyMatchStartResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapCopyMatchStartResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapCopyMatchCancelReq. */
    interface IMapCopyMatchCancelReq {
    }

    /** Represents a MapCopyMatchCancelReq. */
    class MapCopyMatchCancelReq implements IMapCopyMatchCancelReq {

        /**
         * Constructs a new MapCopyMatchCancelReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapCopyMatchCancelReq);

        /**
         * Creates a new MapCopyMatchCancelReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapCopyMatchCancelReq instance
         */
        public static create(properties?: proto.IMapCopyMatchCancelReq): proto.MapCopyMatchCancelReq;

        /**
         * Encodes the specified MapCopyMatchCancelReq message. Does not implicitly {@link proto.MapCopyMatchCancelReq.verify|verify} messages.
         * @param message MapCopyMatchCancelReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapCopyMatchCancelReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapCopyMatchCancelReq message, length delimited. Does not implicitly {@link proto.MapCopyMatchCancelReq.verify|verify} messages.
         * @param message MapCopyMatchCancelReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapCopyMatchCancelReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapCopyMatchCancelReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapCopyMatchCancelReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapCopyMatchCancelReq;

        /**
         * Decodes a MapCopyMatchCancelReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapCopyMatchCancelReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapCopyMatchCancelReq;

        /**
         * Verifies a MapCopyMatchCancelReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapCopyMatchCancelReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapCopyMatchCancelReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapCopyMatchCancelReq;

        /**
         * Creates a plain object from a MapCopyMatchCancelReq message. Also converts values to other types if specified.
         * @param message MapCopyMatchCancelReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapCopyMatchCancelReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapCopyMatchCancelReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapCopyMatchCancelReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapCopyMatchCancelResp. */
    interface IMapCopyMatchCancelResp {

        /** MapCopyMatchCancelResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a MapCopyMatchCancelResp. */
    class MapCopyMatchCancelResp implements IMapCopyMatchCancelResp {

        /**
         * Constructs a new MapCopyMatchCancelResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapCopyMatchCancelResp);

        /** MapCopyMatchCancelResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new MapCopyMatchCancelResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapCopyMatchCancelResp instance
         */
        public static create(properties?: proto.IMapCopyMatchCancelResp): proto.MapCopyMatchCancelResp;

        /**
         * Encodes the specified MapCopyMatchCancelResp message. Does not implicitly {@link proto.MapCopyMatchCancelResp.verify|verify} messages.
         * @param message MapCopyMatchCancelResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapCopyMatchCancelResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapCopyMatchCancelResp message, length delimited. Does not implicitly {@link proto.MapCopyMatchCancelResp.verify|verify} messages.
         * @param message MapCopyMatchCancelResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapCopyMatchCancelResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapCopyMatchCancelResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapCopyMatchCancelResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapCopyMatchCancelResp;

        /**
         * Decodes a MapCopyMatchCancelResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapCopyMatchCancelResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapCopyMatchCancelResp;

        /**
         * Verifies a MapCopyMatchCancelResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapCopyMatchCancelResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapCopyMatchCancelResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapCopyMatchCancelResp;

        /**
         * Creates a plain object from a MapCopyMatchCancelResp message. Also converts values to other types if specified.
         * @param message MapCopyMatchCancelResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapCopyMatchCancelResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapCopyMatchCancelResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapCopyMatchCancelResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapRespawnReq. */
    interface IMapRespawnReq {

        /** MapRespawnReq inPlace */
        inPlace?: (boolean|null);
    }

    /** Represents a MapRespawnReq. */
    class MapRespawnReq implements IMapRespawnReq {

        /**
         * Constructs a new MapRespawnReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapRespawnReq);

        /** MapRespawnReq inPlace. */
        public inPlace: boolean;

        /**
         * Creates a new MapRespawnReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapRespawnReq instance
         */
        public static create(properties?: proto.IMapRespawnReq): proto.MapRespawnReq;

        /**
         * Encodes the specified MapRespawnReq message. Does not implicitly {@link proto.MapRespawnReq.verify|verify} messages.
         * @param message MapRespawnReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapRespawnReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapRespawnReq message, length delimited. Does not implicitly {@link proto.MapRespawnReq.verify|verify} messages.
         * @param message MapRespawnReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapRespawnReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapRespawnReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapRespawnReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapRespawnReq;

        /**
         * Decodes a MapRespawnReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapRespawnReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapRespawnReq;

        /**
         * Verifies a MapRespawnReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapRespawnReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapRespawnReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapRespawnReq;

        /**
         * Creates a plain object from a MapRespawnReq message. Also converts values to other types if specified.
         * @param message MapRespawnReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapRespawnReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapRespawnReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapRespawnReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapRespawnResp. */
    interface IMapRespawnResp {

        /** MapRespawnResp code */
        code?: (proto.ErrorCode|null);

        /** MapRespawnResp mapId */
        mapId?: (number|null);

        /** MapRespawnResp x */
        x?: (number|null);

        /** MapRespawnResp y */
        y?: (number|null);

        /** MapRespawnResp hp */
        hp?: (number|null);

        /** MapRespawnResp mp */
        mp?: (number|null);
    }

    /** Represents a MapRespawnResp. */
    class MapRespawnResp implements IMapRespawnResp {

        /**
         * Constructs a new MapRespawnResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapRespawnResp);

        /** MapRespawnResp code. */
        public code: proto.ErrorCode;

        /** MapRespawnResp mapId. */
        public mapId: number;

        /** MapRespawnResp x. */
        public x: number;

        /** MapRespawnResp y. */
        public y: number;

        /** MapRespawnResp hp. */
        public hp: number;

        /** MapRespawnResp mp. */
        public mp: number;

        /**
         * Creates a new MapRespawnResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapRespawnResp instance
         */
        public static create(properties?: proto.IMapRespawnResp): proto.MapRespawnResp;

        /**
         * Encodes the specified MapRespawnResp message. Does not implicitly {@link proto.MapRespawnResp.verify|verify} messages.
         * @param message MapRespawnResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapRespawnResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapRespawnResp message, length delimited. Does not implicitly {@link proto.MapRespawnResp.verify|verify} messages.
         * @param message MapRespawnResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapRespawnResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapRespawnResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapRespawnResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapRespawnResp;

        /**
         * Decodes a MapRespawnResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapRespawnResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapRespawnResp;

        /**
         * Verifies a MapRespawnResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapRespawnResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapRespawnResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapRespawnResp;

        /**
         * Creates a plain object from a MapRespawnResp message. Also converts values to other types if specified.
         * @param message MapRespawnResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapRespawnResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapRespawnResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapRespawnResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapLineListReq. */
    interface IMapLineListReq {

        /** MapLineListReq mapId */
        mapId?: (number|null);
    }

    /** Represents a MapLineListReq. */
    class MapLineListReq implements IMapLineListReq {

        /**
         * Constructs a new MapLineListReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapLineListReq);

        /** MapLineListReq mapId. */
        public mapId: number;

        /**
         * Creates a new MapLineListReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapLineListReq instance
         */
        public static create(properties?: proto.IMapLineListReq): proto.MapLineListReq;

        /**
         * Encodes the specified MapLineListReq message. Does not implicitly {@link proto.MapLineListReq.verify|verify} messages.
         * @param message MapLineListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapLineListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapLineListReq message, length delimited. Does not implicitly {@link proto.MapLineListReq.verify|verify} messages.
         * @param message MapLineListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapLineListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapLineListReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapLineListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapLineListReq;

        /**
         * Decodes a MapLineListReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapLineListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapLineListReq;

        /**
         * Verifies a MapLineListReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapLineListReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapLineListReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapLineListReq;

        /**
         * Creates a plain object from a MapLineListReq message. Also converts values to other types if specified.
         * @param message MapLineListReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapLineListReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapLineListReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapLineListReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapLineListResp. */
    interface IMapLineListResp {

        /** MapLineListResp code */
        code?: (proto.ErrorCode|null);

        /** MapLineListResp mapId */
        mapId?: (number|null);

        /** MapLineListResp currentLineId */
        currentLineId?: (number|null);

        /** MapLineListResp maxLines */
        maxLines?: (number|null);

        /** MapLineListResp lines */
        lines?: (proto.IMapLineInfo[]|null);
    }

    /** Represents a MapLineListResp. */
    class MapLineListResp implements IMapLineListResp {

        /**
         * Constructs a new MapLineListResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapLineListResp);

        /** MapLineListResp code. */
        public code: proto.ErrorCode;

        /** MapLineListResp mapId. */
        public mapId: number;

        /** MapLineListResp currentLineId. */
        public currentLineId: number;

        /** MapLineListResp maxLines. */
        public maxLines: number;

        /** MapLineListResp lines. */
        public lines: proto.IMapLineInfo[];

        /**
         * Creates a new MapLineListResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapLineListResp instance
         */
        public static create(properties?: proto.IMapLineListResp): proto.MapLineListResp;

        /**
         * Encodes the specified MapLineListResp message. Does not implicitly {@link proto.MapLineListResp.verify|verify} messages.
         * @param message MapLineListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapLineListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapLineListResp message, length delimited. Does not implicitly {@link proto.MapLineListResp.verify|verify} messages.
         * @param message MapLineListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapLineListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapLineListResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapLineListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapLineListResp;

        /**
         * Decodes a MapLineListResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapLineListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapLineListResp;

        /**
         * Verifies a MapLineListResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapLineListResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapLineListResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapLineListResp;

        /**
         * Creates a plain object from a MapLineListResp message. Also converts values to other types if specified.
         * @param message MapLineListResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapLineListResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapLineListResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapLineListResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSwitchLineReq. */
    interface IMapSwitchLineReq {

        /** MapSwitchLineReq targetLineId */
        targetLineId?: (number|null);

        /** MapSwitchLineReq followTeamLeader */
        followTeamLeader?: (boolean|null);
    }

    /** Represents a MapSwitchLineReq. */
    class MapSwitchLineReq implements IMapSwitchLineReq {

        /**
         * Constructs a new MapSwitchLineReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSwitchLineReq);

        /** MapSwitchLineReq targetLineId. */
        public targetLineId: number;

        /** MapSwitchLineReq followTeamLeader. */
        public followTeamLeader: boolean;

        /**
         * Creates a new MapSwitchLineReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSwitchLineReq instance
         */
        public static create(properties?: proto.IMapSwitchLineReq): proto.MapSwitchLineReq;

        /**
         * Encodes the specified MapSwitchLineReq message. Does not implicitly {@link proto.MapSwitchLineReq.verify|verify} messages.
         * @param message MapSwitchLineReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSwitchLineReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSwitchLineReq message, length delimited. Does not implicitly {@link proto.MapSwitchLineReq.verify|verify} messages.
         * @param message MapSwitchLineReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSwitchLineReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSwitchLineReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSwitchLineReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSwitchLineReq;

        /**
         * Decodes a MapSwitchLineReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSwitchLineReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSwitchLineReq;

        /**
         * Verifies a MapSwitchLineReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSwitchLineReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSwitchLineReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSwitchLineReq;

        /**
         * Creates a plain object from a MapSwitchLineReq message. Also converts values to other types if specified.
         * @param message MapSwitchLineReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSwitchLineReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSwitchLineReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSwitchLineReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSwitchLineResp. */
    interface IMapSwitchLineResp {

        /** MapSwitchLineResp code */
        code?: (proto.ErrorCode|null);

        /** MapSwitchLineResp mapId */
        mapId?: (number|null);

        /** MapSwitchLineResp lineId */
        lineId?: (number|null);

        /** MapSwitchLineResp mapIndex */
        mapIndex?: (number|Long|null);

        /** MapSwitchLineResp cdEndMillis */
        cdEndMillis?: (number|Long|null);
    }

    /** Represents a MapSwitchLineResp. */
    class MapSwitchLineResp implements IMapSwitchLineResp {

        /**
         * Constructs a new MapSwitchLineResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSwitchLineResp);

        /** MapSwitchLineResp code. */
        public code: proto.ErrorCode;

        /** MapSwitchLineResp mapId. */
        public mapId: number;

        /** MapSwitchLineResp lineId. */
        public lineId: number;

        /** MapSwitchLineResp mapIndex. */
        public mapIndex: (number|Long);

        /** MapSwitchLineResp cdEndMillis. */
        public cdEndMillis: (number|Long);

        /**
         * Creates a new MapSwitchLineResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSwitchLineResp instance
         */
        public static create(properties?: proto.IMapSwitchLineResp): proto.MapSwitchLineResp;

        /**
         * Encodes the specified MapSwitchLineResp message. Does not implicitly {@link proto.MapSwitchLineResp.verify|verify} messages.
         * @param message MapSwitchLineResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSwitchLineResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSwitchLineResp message, length delimited. Does not implicitly {@link proto.MapSwitchLineResp.verify|verify} messages.
         * @param message MapSwitchLineResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSwitchLineResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSwitchLineResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSwitchLineResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSwitchLineResp;

        /**
         * Decodes a MapSwitchLineResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSwitchLineResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSwitchLineResp;

        /**
         * Verifies a MapSwitchLineResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSwitchLineResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSwitchLineResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSwitchLineResp;

        /**
         * Creates a plain object from a MapSwitchLineResp message. Also converts values to other types if specified.
         * @param message MapSwitchLineResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSwitchLineResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSwitchLineResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSwitchLineResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapEntityChangePush. */
    interface IMapEntityChangePush {

        /** MapEntityChangePush addEntities */
        addEntities?: (proto.IMapEntity[]|null);

        /** MapEntityChangePush delEntityIds */
        delEntityIds?: (number[]|null);
    }

    /** Represents a MapEntityChangePush. */
    class MapEntityChangePush implements IMapEntityChangePush {

        /**
         * Constructs a new MapEntityChangePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapEntityChangePush);

        /** MapEntityChangePush addEntities. */
        public addEntities: proto.IMapEntity[];

        /** MapEntityChangePush delEntityIds. */
        public delEntityIds: number[];

        /**
         * Creates a new MapEntityChangePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapEntityChangePush instance
         */
        public static create(properties?: proto.IMapEntityChangePush): proto.MapEntityChangePush;

        /**
         * Encodes the specified MapEntityChangePush message. Does not implicitly {@link proto.MapEntityChangePush.verify|verify} messages.
         * @param message MapEntityChangePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapEntityChangePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapEntityChangePush message, length delimited. Does not implicitly {@link proto.MapEntityChangePush.verify|verify} messages.
         * @param message MapEntityChangePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapEntityChangePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapEntityChangePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapEntityChangePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapEntityChangePush;

        /**
         * Decodes a MapEntityChangePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapEntityChangePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapEntityChangePush;

        /**
         * Verifies a MapEntityChangePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapEntityChangePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapEntityChangePush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapEntityChangePush;

        /**
         * Creates a plain object from a MapEntityChangePush message. Also converts values to other types if specified.
         * @param message MapEntityChangePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapEntityChangePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapEntityChangePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapEntityChangePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapMovePush. */
    interface IMapMovePush {

        /** MapMovePush entityId */
        entityId?: (number|null);

        /** MapMovePush x */
        x?: (number|null);

        /** MapMovePush y */
        y?: (number|null);

        /** MapMovePush path */
        path?: (proto.IMapPoint[]|null);
    }

    /** Represents a MapMovePush. */
    class MapMovePush implements IMapMovePush {

        /**
         * Constructs a new MapMovePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapMovePush);

        /** MapMovePush entityId. */
        public entityId: number;

        /** MapMovePush x. */
        public x: number;

        /** MapMovePush y. */
        public y: number;

        /** MapMovePush path. */
        public path: proto.IMapPoint[];

        /**
         * Creates a new MapMovePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapMovePush instance
         */
        public static create(properties?: proto.IMapMovePush): proto.MapMovePush;

        /**
         * Encodes the specified MapMovePush message. Does not implicitly {@link proto.MapMovePush.verify|verify} messages.
         * @param message MapMovePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapMovePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapMovePush message, length delimited. Does not implicitly {@link proto.MapMovePush.verify|verify} messages.
         * @param message MapMovePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapMovePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapMovePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapMovePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapMovePush;

        /**
         * Decodes a MapMovePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapMovePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapMovePush;

        /**
         * Verifies a MapMovePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapMovePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapMovePush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapMovePush;

        /**
         * Creates a plain object from a MapMovePush message. Also converts values to other types if specified.
         * @param message MapMovePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapMovePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapMovePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapMovePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSkillCastPush. */
    interface IMapSkillCastPush {

        /** MapSkillCastPush casterId */
        casterId?: (number|null);

        /** MapSkillCastPush skillId */
        skillId?: (number|null);

        /** MapSkillCastPush targetEntityId */
        targetEntityId?: (number|null);

        /** MapSkillCastPush x */
        x?: (number|null);

        /** MapSkillCastPush y */
        y?: (number|null);

        /** MapSkillCastPush hits */
        hits?: (proto.ISkillHitEffect[]|null);

        /** MapSkillCastPush dirX */
        dirX?: (number|null);

        /** MapSkillCastPush dirY */
        dirY?: (number|null);

        /** MapSkillCastPush actionTimeMs */
        actionTimeMs?: (number|null);

        /** MapSkillCastPush isHit */
        isHit?: (boolean|null);
    }

    /** Represents a MapSkillCastPush. */
    class MapSkillCastPush implements IMapSkillCastPush {

        /**
         * Constructs a new MapSkillCastPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSkillCastPush);

        /** MapSkillCastPush casterId. */
        public casterId: number;

        /** MapSkillCastPush skillId. */
        public skillId: number;

        /** MapSkillCastPush targetEntityId. */
        public targetEntityId: number;

        /** MapSkillCastPush x. */
        public x: number;

        /** MapSkillCastPush y. */
        public y: number;

        /** MapSkillCastPush hits. */
        public hits: proto.ISkillHitEffect[];

        /** MapSkillCastPush dirX. */
        public dirX: number;

        /** MapSkillCastPush dirY. */
        public dirY: number;

        /** MapSkillCastPush actionTimeMs. */
        public actionTimeMs: number;

        /** MapSkillCastPush isHit. */
        public isHit: boolean;

        /**
         * Creates a new MapSkillCastPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSkillCastPush instance
         */
        public static create(properties?: proto.IMapSkillCastPush): proto.MapSkillCastPush;

        /**
         * Encodes the specified MapSkillCastPush message. Does not implicitly {@link proto.MapSkillCastPush.verify|verify} messages.
         * @param message MapSkillCastPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSkillCastPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSkillCastPush message, length delimited. Does not implicitly {@link proto.MapSkillCastPush.verify|verify} messages.
         * @param message MapSkillCastPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSkillCastPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSkillCastPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSkillCastPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSkillCastPush;

        /**
         * Decodes a MapSkillCastPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSkillCastPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSkillCastPush;

        /**
         * Verifies a MapSkillCastPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSkillCastPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSkillCastPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSkillCastPush;

        /**
         * Creates a plain object from a MapSkillCastPush message. Also converts values to other types if specified.
         * @param message MapSkillCastPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSkillCastPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSkillCastPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSkillCastPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSkillTickPush. */
    interface IMapSkillTickPush {

        /** MapSkillTickPush casterId */
        casterId?: (number|null);

        /** MapSkillTickPush skillId */
        skillId?: (number|null);

        /** MapSkillTickPush x */
        x?: (number|null);

        /** MapSkillTickPush y */
        y?: (number|null);

        /** MapSkillTickPush hits */
        hits?: (proto.ISkillHitEffect[]|null);

        /** MapSkillTickPush objectId */
        objectId?: (number|null);

        /** MapSkillTickPush buffConfigId */
        buffConfigId?: (number|null);
    }

    /** Represents a MapSkillTickPush. */
    class MapSkillTickPush implements IMapSkillTickPush {

        /**
         * Constructs a new MapSkillTickPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSkillTickPush);

        /** MapSkillTickPush casterId. */
        public casterId: number;

        /** MapSkillTickPush skillId. */
        public skillId: number;

        /** MapSkillTickPush x. */
        public x: number;

        /** MapSkillTickPush y. */
        public y: number;

        /** MapSkillTickPush hits. */
        public hits: proto.ISkillHitEffect[];

        /** MapSkillTickPush objectId. */
        public objectId: number;

        /** MapSkillTickPush buffConfigId. */
        public buffConfigId: number;

        /**
         * Creates a new MapSkillTickPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSkillTickPush instance
         */
        public static create(properties?: proto.IMapSkillTickPush): proto.MapSkillTickPush;

        /**
         * Encodes the specified MapSkillTickPush message. Does not implicitly {@link proto.MapSkillTickPush.verify|verify} messages.
         * @param message MapSkillTickPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSkillTickPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSkillTickPush message, length delimited. Does not implicitly {@link proto.MapSkillTickPush.verify|verify} messages.
         * @param message MapSkillTickPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSkillTickPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSkillTickPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSkillTickPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSkillTickPush;

        /**
         * Decodes a MapSkillTickPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSkillTickPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSkillTickPush;

        /**
         * Verifies a MapSkillTickPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSkillTickPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSkillTickPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSkillTickPush;

        /**
         * Creates a plain object from a MapSkillTickPush message. Also converts values to other types if specified.
         * @param message MapSkillTickPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSkillTickPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSkillTickPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSkillTickPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSkillOverPush. */
    interface IMapSkillOverPush {

        /** MapSkillOverPush casterId */
        casterId?: (number|null);

        /** MapSkillOverPush skillId */
        skillId?: (number|null);
    }

    /** Represents a MapSkillOverPush. */
    class MapSkillOverPush implements IMapSkillOverPush {

        /**
         * Constructs a new MapSkillOverPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSkillOverPush);

        /** MapSkillOverPush casterId. */
        public casterId: number;

        /** MapSkillOverPush skillId. */
        public skillId: number;

        /**
         * Creates a new MapSkillOverPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSkillOverPush instance
         */
        public static create(properties?: proto.IMapSkillOverPush): proto.MapSkillOverPush;

        /**
         * Encodes the specified MapSkillOverPush message. Does not implicitly {@link proto.MapSkillOverPush.verify|verify} messages.
         * @param message MapSkillOverPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSkillOverPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSkillOverPush message, length delimited. Does not implicitly {@link proto.MapSkillOverPush.verify|verify} messages.
         * @param message MapSkillOverPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSkillOverPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSkillOverPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSkillOverPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSkillOverPush;

        /**
         * Decodes a MapSkillOverPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSkillOverPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSkillOverPush;

        /**
         * Verifies a MapSkillOverPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSkillOverPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSkillOverPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSkillOverPush;

        /**
         * Creates a plain object from a MapSkillOverPush message. Also converts values to other types if specified.
         * @param message MapSkillOverPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSkillOverPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSkillOverPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSkillOverPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapBuffChangePush. */
    interface IMapBuffChangePush {

        /** MapBuffChangePush entityId */
        entityId?: (number|null);

        /** MapBuffChangePush changes */
        changes?: (proto.IMapBuffChange[]|null);
    }

    /** Represents a MapBuffChangePush. */
    class MapBuffChangePush implements IMapBuffChangePush {

        /**
         * Constructs a new MapBuffChangePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapBuffChangePush);

        /** MapBuffChangePush entityId. */
        public entityId: number;

        /** MapBuffChangePush changes. */
        public changes: proto.IMapBuffChange[];

        /**
         * Creates a new MapBuffChangePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapBuffChangePush instance
         */
        public static create(properties?: proto.IMapBuffChangePush): proto.MapBuffChangePush;

        /**
         * Encodes the specified MapBuffChangePush message. Does not implicitly {@link proto.MapBuffChangePush.verify|verify} messages.
         * @param message MapBuffChangePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapBuffChangePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapBuffChangePush message, length delimited. Does not implicitly {@link proto.MapBuffChangePush.verify|verify} messages.
         * @param message MapBuffChangePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapBuffChangePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapBuffChangePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapBuffChangePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapBuffChangePush;

        /**
         * Decodes a MapBuffChangePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapBuffChangePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapBuffChangePush;

        /**
         * Verifies a MapBuffChangePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapBuffChangePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapBuffChangePush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapBuffChangePush;

        /**
         * Creates a plain object from a MapBuffChangePush message. Also converts values to other types if specified.
         * @param message MapBuffChangePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapBuffChangePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapBuffChangePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapBuffChangePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapEntityStatPush. */
    interface IMapEntityStatPush {

        /** MapEntityStatPush entityId */
        entityId?: (number|null);

        /** MapEntityStatPush hp */
        hp?: (number|null);

        /** MapEntityStatPush hpMax */
        hpMax?: (number|null);

        /** MapEntityStatPush mp */
        mp?: (number|null);

        /** MapEntityStatPush mpMax */
        mpMax?: (number|null);

        /** MapEntityStatPush level */
        level?: (number|null);

        /** MapEntityStatPush titleId */
        titleId?: (number|null);

        /** MapEntityStatPush weaponId */
        weaponId?: (number|null);
    }

    /** Represents a MapEntityStatPush. */
    class MapEntityStatPush implements IMapEntityStatPush {

        /**
         * Constructs a new MapEntityStatPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapEntityStatPush);

        /** MapEntityStatPush entityId. */
        public entityId: number;

        /** MapEntityStatPush hp. */
        public hp: number;

        /** MapEntityStatPush hpMax. */
        public hpMax: number;

        /** MapEntityStatPush mp. */
        public mp: number;

        /** MapEntityStatPush mpMax. */
        public mpMax: number;

        /** MapEntityStatPush level. */
        public level: number;

        /** MapEntityStatPush titleId. */
        public titleId: number;

        /** MapEntityStatPush weaponId. */
        public weaponId: number;

        /**
         * Creates a new MapEntityStatPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapEntityStatPush instance
         */
        public static create(properties?: proto.IMapEntityStatPush): proto.MapEntityStatPush;

        /**
         * Encodes the specified MapEntityStatPush message. Does not implicitly {@link proto.MapEntityStatPush.verify|verify} messages.
         * @param message MapEntityStatPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapEntityStatPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapEntityStatPush message, length delimited. Does not implicitly {@link proto.MapEntityStatPush.verify|verify} messages.
         * @param message MapEntityStatPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapEntityStatPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapEntityStatPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapEntityStatPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapEntityStatPush;

        /**
         * Decodes a MapEntityStatPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapEntityStatPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapEntityStatPush;

        /**
         * Verifies a MapEntityStatPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapEntityStatPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapEntityStatPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapEntityStatPush;

        /**
         * Creates a plain object from a MapEntityStatPush message. Also converts values to other types if specified.
         * @param message MapEntityStatPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapEntityStatPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapEntityStatPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapEntityStatPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSwitchPush. */
    interface IMapSwitchPush {

        /** MapSwitchPush mapId */
        mapId?: (number|null);

        /** MapSwitchPush mapIndex */
        mapIndex?: (number|Long|null);

        /** MapSwitchPush isCross */
        isCross?: (boolean|null);

        /** MapSwitchPush reason */
        reason?: (string|null);

        /** MapSwitchPush lineId */
        lineId?: (number|null);
    }

    /** Represents a MapSwitchPush. */
    class MapSwitchPush implements IMapSwitchPush {

        /**
         * Constructs a new MapSwitchPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSwitchPush);

        /** MapSwitchPush mapId. */
        public mapId: number;

        /** MapSwitchPush mapIndex. */
        public mapIndex: (number|Long);

        /** MapSwitchPush isCross. */
        public isCross: boolean;

        /** MapSwitchPush reason. */
        public reason: string;

        /** MapSwitchPush lineId. */
        public lineId: number;

        /**
         * Creates a new MapSwitchPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSwitchPush instance
         */
        public static create(properties?: proto.IMapSwitchPush): proto.MapSwitchPush;

        /**
         * Encodes the specified MapSwitchPush message. Does not implicitly {@link proto.MapSwitchPush.verify|verify} messages.
         * @param message MapSwitchPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSwitchPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSwitchPush message, length delimited. Does not implicitly {@link proto.MapSwitchPush.verify|verify} messages.
         * @param message MapSwitchPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSwitchPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSwitchPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSwitchPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSwitchPush;

        /**
         * Decodes a MapSwitchPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSwitchPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSwitchPush;

        /**
         * Verifies a MapSwitchPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSwitchPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSwitchPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSwitchPush;

        /**
         * Creates a plain object from a MapSwitchPush message. Also converts values to other types if specified.
         * @param message MapSwitchPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSwitchPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSwitchPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSwitchPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapCopyMatchSuccessPush. */
    interface IMapCopyMatchSuccessPush {

        /** MapCopyMatchSuccessPush doorId */
        doorId?: (number|null);

        /** MapCopyMatchSuccessPush mapId */
        mapId?: (number|null);

        /** MapCopyMatchSuccessPush mapIndex */
        mapIndex?: (number|Long|null);
    }

    /** Represents a MapCopyMatchSuccessPush. */
    class MapCopyMatchSuccessPush implements IMapCopyMatchSuccessPush {

        /**
         * Constructs a new MapCopyMatchSuccessPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapCopyMatchSuccessPush);

        /** MapCopyMatchSuccessPush doorId. */
        public doorId: number;

        /** MapCopyMatchSuccessPush mapId. */
        public mapId: number;

        /** MapCopyMatchSuccessPush mapIndex. */
        public mapIndex: (number|Long);

        /**
         * Creates a new MapCopyMatchSuccessPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapCopyMatchSuccessPush instance
         */
        public static create(properties?: proto.IMapCopyMatchSuccessPush): proto.MapCopyMatchSuccessPush;

        /**
         * Encodes the specified MapCopyMatchSuccessPush message. Does not implicitly {@link proto.MapCopyMatchSuccessPush.verify|verify} messages.
         * @param message MapCopyMatchSuccessPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapCopyMatchSuccessPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapCopyMatchSuccessPush message, length delimited. Does not implicitly {@link proto.MapCopyMatchSuccessPush.verify|verify} messages.
         * @param message MapCopyMatchSuccessPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapCopyMatchSuccessPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapCopyMatchSuccessPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapCopyMatchSuccessPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapCopyMatchSuccessPush;

        /**
         * Decodes a MapCopyMatchSuccessPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapCopyMatchSuccessPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapCopyMatchSuccessPush;

        /**
         * Verifies a MapCopyMatchSuccessPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapCopyMatchSuccessPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapCopyMatchSuccessPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapCopyMatchSuccessPush;

        /**
         * Creates a plain object from a MapCopyMatchSuccessPush message. Also converts values to other types if specified.
         * @param message MapCopyMatchSuccessPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapCopyMatchSuccessPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapCopyMatchSuccessPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapCopyMatchSuccessPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapBossStatusPush. */
    interface IMapBossStatusPush {

        /** MapBossStatusPush monsterId */
        monsterId?: (number|null);

        /** MapBossStatusPush name */
        name?: (string|null);

        /** MapBossStatusPush alive */
        alive?: (boolean|null);

        /** MapBossStatusPush hp */
        hp?: (number|null);

        /** MapBossStatusPush hpMax */
        hpMax?: (number|null);

        /** MapBossStatusPush respawnAtMillis */
        respawnAtMillis?: (number|Long|null);

        /** MapBossStatusPush damageTop */
        damageTop?: (proto.IBossDamageEntry[]|null);
    }

    /** Represents a MapBossStatusPush. */
    class MapBossStatusPush implements IMapBossStatusPush {

        /**
         * Constructs a new MapBossStatusPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapBossStatusPush);

        /** MapBossStatusPush monsterId. */
        public monsterId: number;

        /** MapBossStatusPush name. */
        public name: string;

        /** MapBossStatusPush alive. */
        public alive: boolean;

        /** MapBossStatusPush hp. */
        public hp: number;

        /** MapBossStatusPush hpMax. */
        public hpMax: number;

        /** MapBossStatusPush respawnAtMillis. */
        public respawnAtMillis: (number|Long);

        /** MapBossStatusPush damageTop. */
        public damageTop: proto.IBossDamageEntry[];

        /**
         * Creates a new MapBossStatusPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapBossStatusPush instance
         */
        public static create(properties?: proto.IMapBossStatusPush): proto.MapBossStatusPush;

        /**
         * Encodes the specified MapBossStatusPush message. Does not implicitly {@link proto.MapBossStatusPush.verify|verify} messages.
         * @param message MapBossStatusPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapBossStatusPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapBossStatusPush message, length delimited. Does not implicitly {@link proto.MapBossStatusPush.verify|verify} messages.
         * @param message MapBossStatusPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapBossStatusPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapBossStatusPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapBossStatusPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapBossStatusPush;

        /**
         * Decodes a MapBossStatusPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapBossStatusPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapBossStatusPush;

        /**
         * Verifies a MapBossStatusPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapBossStatusPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapBossStatusPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapBossStatusPush;

        /**
         * Creates a plain object from a MapBossStatusPush message. Also converts values to other types if specified.
         * @param message MapBossStatusPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapBossStatusPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapBossStatusPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapBossStatusPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapPlayerDeadPush. */
    interface IMapPlayerDeadPush {

        /** MapPlayerDeadPush killerName */
        killerName?: (string|null);

        /** MapPlayerDeadPush droppedItemId */
        droppedItemId?: (number|null);

        /** MapPlayerDeadPush respawnReadyAtMillis */
        respawnReadyAtMillis?: (number|Long|null);

        /** MapPlayerDeadPush inPlaceGold */
        inPlaceGold?: (number|Long|null);
    }

    /** Represents a MapPlayerDeadPush. */
    class MapPlayerDeadPush implements IMapPlayerDeadPush {

        /**
         * Constructs a new MapPlayerDeadPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapPlayerDeadPush);

        /** MapPlayerDeadPush killerName. */
        public killerName: string;

        /** MapPlayerDeadPush droppedItemId. */
        public droppedItemId: number;

        /** MapPlayerDeadPush respawnReadyAtMillis. */
        public respawnReadyAtMillis: (number|Long);

        /** MapPlayerDeadPush inPlaceGold. */
        public inPlaceGold: (number|Long);

        /**
         * Creates a new MapPlayerDeadPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapPlayerDeadPush instance
         */
        public static create(properties?: proto.IMapPlayerDeadPush): proto.MapPlayerDeadPush;

        /**
         * Encodes the specified MapPlayerDeadPush message. Does not implicitly {@link proto.MapPlayerDeadPush.verify|verify} messages.
         * @param message MapPlayerDeadPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapPlayerDeadPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapPlayerDeadPush message, length delimited. Does not implicitly {@link proto.MapPlayerDeadPush.verify|verify} messages.
         * @param message MapPlayerDeadPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapPlayerDeadPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapPlayerDeadPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapPlayerDeadPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapPlayerDeadPush;

        /**
         * Decodes a MapPlayerDeadPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapPlayerDeadPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapPlayerDeadPush;

        /**
         * Verifies a MapPlayerDeadPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapPlayerDeadPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapPlayerDeadPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapPlayerDeadPush;

        /**
         * Creates a plain object from a MapPlayerDeadPush message. Also converts values to other types if specified.
         * @param message MapPlayerDeadPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapPlayerDeadPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapPlayerDeadPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapPlayerDeadPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSkillEffectPush. */
    interface IMapSkillEffectPush {

        /** MapSkillEffectPush kind */
        kind?: (proto.SkillEffectKind|null);

        /** MapSkillEffectPush casterId */
        casterId?: (number|null);

        /** MapSkillEffectPush skillId */
        skillId?: (number|null);

        /** MapSkillEffectPush targetEntityId */
        targetEntityId?: (number|null);

        /** MapSkillEffectPush fromX */
        fromX?: (number|null);

        /** MapSkillEffectPush fromY */
        fromY?: (number|null);

        /** MapSkillEffectPush toX */
        toX?: (number|null);

        /** MapSkillEffectPush toY */
        toY?: (number|null);

        /** MapSkillEffectPush durationMs */
        durationMs?: (number|null);

        /** MapSkillEffectPush radius */
        radius?: (number|null);

        /** MapSkillEffectPush objectId */
        objectId?: (number|null);

        /** MapSkillEffectPush points */
        points?: (proto.IMapPoint[]|null);

        /** MapSkillEffectPush entityIds */
        entityIds?: (number[]|null);

        /** MapSkillEffectPush friendly */
        friendly?: (boolean|null);
    }

    /** Represents a MapSkillEffectPush. */
    class MapSkillEffectPush implements IMapSkillEffectPush {

        /**
         * Constructs a new MapSkillEffectPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSkillEffectPush);

        /** MapSkillEffectPush kind. */
        public kind: proto.SkillEffectKind;

        /** MapSkillEffectPush casterId. */
        public casterId: number;

        /** MapSkillEffectPush skillId. */
        public skillId: number;

        /** MapSkillEffectPush targetEntityId. */
        public targetEntityId: number;

        /** MapSkillEffectPush fromX. */
        public fromX: number;

        /** MapSkillEffectPush fromY. */
        public fromY: number;

        /** MapSkillEffectPush toX. */
        public toX: number;

        /** MapSkillEffectPush toY. */
        public toY: number;

        /** MapSkillEffectPush durationMs. */
        public durationMs: number;

        /** MapSkillEffectPush radius. */
        public radius: number;

        /** MapSkillEffectPush objectId. */
        public objectId: number;

        /** MapSkillEffectPush points. */
        public points: proto.IMapPoint[];

        /** MapSkillEffectPush entityIds. */
        public entityIds: number[];

        /** MapSkillEffectPush friendly. */
        public friendly: boolean;

        /**
         * Creates a new MapSkillEffectPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSkillEffectPush instance
         */
        public static create(properties?: proto.IMapSkillEffectPush): proto.MapSkillEffectPush;

        /**
         * Encodes the specified MapSkillEffectPush message. Does not implicitly {@link proto.MapSkillEffectPush.verify|verify} messages.
         * @param message MapSkillEffectPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSkillEffectPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSkillEffectPush message, length delimited. Does not implicitly {@link proto.MapSkillEffectPush.verify|verify} messages.
         * @param message MapSkillEffectPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSkillEffectPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSkillEffectPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSkillEffectPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSkillEffectPush;

        /**
         * Decodes a MapSkillEffectPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSkillEffectPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSkillEffectPush;

        /**
         * Verifies a MapSkillEffectPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSkillEffectPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSkillEffectPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSkillEffectPush;

        /**
         * Creates a plain object from a MapSkillEffectPush message. Also converts values to other types if specified.
         * @param message MapSkillEffectPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSkillEffectPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSkillEffectPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSkillEffectPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapNumericSyncPush. */
    interface IMapNumericSyncPush {

        /** MapNumericSyncPush entities */
        entities?: (proto.IEntityNumericState[]|null);

        /** MapNumericSyncPush panel */
        panel?: (proto.INumericValue[]|null);
    }

    /** Represents a MapNumericSyncPush. */
    class MapNumericSyncPush implements IMapNumericSyncPush {

        /**
         * Constructs a new MapNumericSyncPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapNumericSyncPush);

        /** MapNumericSyncPush entities. */
        public entities: proto.IEntityNumericState[];

        /** MapNumericSyncPush panel. */
        public panel: proto.INumericValue[];

        /**
         * Creates a new MapNumericSyncPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapNumericSyncPush instance
         */
        public static create(properties?: proto.IMapNumericSyncPush): proto.MapNumericSyncPush;

        /**
         * Encodes the specified MapNumericSyncPush message. Does not implicitly {@link proto.MapNumericSyncPush.verify|verify} messages.
         * @param message MapNumericSyncPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapNumericSyncPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapNumericSyncPush message, length delimited. Does not implicitly {@link proto.MapNumericSyncPush.verify|verify} messages.
         * @param message MapNumericSyncPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapNumericSyncPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapNumericSyncPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapNumericSyncPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapNumericSyncPush;

        /**
         * Decodes a MapNumericSyncPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapNumericSyncPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapNumericSyncPush;

        /**
         * Verifies a MapNumericSyncPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapNumericSyncPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapNumericSyncPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapNumericSyncPush;

        /**
         * Creates a plain object from a MapNumericSyncPush message. Also converts values to other types if specified.
         * @param message MapNumericSyncPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapNumericSyncPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapNumericSyncPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapNumericSyncPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapSkillStatePush. */
    interface IMapSkillStatePush {

        /** MapSkillStatePush skills */
        skills?: (proto.ISkillRuntimeInfo[]|null);

        /** MapSkillStatePush resetAll */
        resetAll?: (boolean|null);
    }

    /** Represents a MapSkillStatePush. */
    class MapSkillStatePush implements IMapSkillStatePush {

        /**
         * Constructs a new MapSkillStatePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapSkillStatePush);

        /** MapSkillStatePush skills. */
        public skills: proto.ISkillRuntimeInfo[];

        /** MapSkillStatePush resetAll. */
        public resetAll: boolean;

        /**
         * Creates a new MapSkillStatePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapSkillStatePush instance
         */
        public static create(properties?: proto.IMapSkillStatePush): proto.MapSkillStatePush;

        /**
         * Encodes the specified MapSkillStatePush message. Does not implicitly {@link proto.MapSkillStatePush.verify|verify} messages.
         * @param message MapSkillStatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapSkillStatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapSkillStatePush message, length delimited. Does not implicitly {@link proto.MapSkillStatePush.verify|verify} messages.
         * @param message MapSkillStatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapSkillStatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapSkillStatePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapSkillStatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapSkillStatePush;

        /**
         * Decodes a MapSkillStatePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapSkillStatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapSkillStatePush;

        /**
         * Verifies a MapSkillStatePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapSkillStatePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapSkillStatePush
         */
        public static fromObject(object: { [k: string]: any }): proto.MapSkillStatePush;

        /**
         * Creates a plain object from a MapSkillStatePush message. Also converts values to other types if specified.
         * @param message MapSkillStatePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapSkillStatePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapSkillStatePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapSkillStatePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapPoint. */
    interface IMapPoint {

        /** MapPoint x */
        x?: (number|null);

        /** MapPoint y */
        y?: (number|null);
    }

    /** Represents a MapPoint. */
    class MapPoint implements IMapPoint {

        /**
         * Constructs a new MapPoint.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapPoint);

        /** MapPoint x. */
        public x: number;

        /** MapPoint y. */
        public y: number;

        /**
         * Creates a new MapPoint instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapPoint instance
         */
        public static create(properties?: proto.IMapPoint): proto.MapPoint;

        /**
         * Encodes the specified MapPoint message. Does not implicitly {@link proto.MapPoint.verify|verify} messages.
         * @param message MapPoint message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapPoint, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapPoint message, length delimited. Does not implicitly {@link proto.MapPoint.verify|verify} messages.
         * @param message MapPoint message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapPoint, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapPoint message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapPoint
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapPoint;

        /**
         * Decodes a MapPoint message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapPoint
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapPoint;

        /**
         * Verifies a MapPoint message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapPoint message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapPoint
         */
        public static fromObject(object: { [k: string]: any }): proto.MapPoint;

        /**
         * Creates a plain object from a MapPoint message. Also converts values to other types if specified.
         * @param message MapPoint
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapPoint, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapPoint to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapPoint
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** MapEntityType enum. */
    enum MapEntityType {
        EntityUnknown = 0,
        EntityPlayer = 1,
        EntityMonster = 2,
        EntityDropItem = 3,
        EntitySummon = 4,
        EntityDummy = 5
    }

    /** Properties of a MapEntity. */
    interface IMapEntity {

        /** MapEntity entityId */
        entityId?: (number|null);

        /** MapEntity type */
        type?: (proto.MapEntityType|null);

        /** MapEntity x */
        x?: (number|null);

        /** MapEntity y */
        y?: (number|null);

        /** MapEntity path */
        path?: (proto.IMapPoint[]|null);

        /** MapEntity roleId */
        roleId?: (number|Long|null);

        /** MapEntity sectorId */
        sectorId?: (number|null);

        /** MapEntity heroId */
        heroId?: (number|null);

        /** MapEntity monsterId */
        monsterId?: (number|null);

        /** MapEntity itemId */
        itemId?: (number|null);

        /** MapEntity itemNum */
        itemNum?: (number|null);

        /** MapEntity name */
        name?: (string|null);

        /** MapEntity level */
        level?: (number|null);

        /** MapEntity hp */
        hp?: (number|null);

        /** MapEntity hpMax */
        hpMax?: (number|null);

        /** MapEntity titleId */
        titleId?: (number|null);

        /** MapEntity weaponId */
        weaponId?: (number|null);

        /** MapEntity teamId */
        teamId?: (number|Long|null);

        /** MapEntity stunned */
        stunned?: (boolean|null);

        /** MapEntity shield */
        shield?: (number|null);

        /** MapEntity stateFlags */
        stateFlags?: (number|null);

        /** MapEntity moveSpeed */
        moveSpeed?: (number|null);

        /** MapEntity buffs */
        buffs?: (proto.IMapBuffSnapshot[]|null);

        /** MapEntity ownerEntityId */
        ownerEntityId?: (number|null);

        /** MapEntity shieldMax */
        shieldMax?: (number|null);

        /** MapEntity summonId */
        summonId?: (number|null);
    }

    /** Represents a MapEntity. */
    class MapEntity implements IMapEntity {

        /**
         * Constructs a new MapEntity.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapEntity);

        /** MapEntity entityId. */
        public entityId: number;

        /** MapEntity type. */
        public type: proto.MapEntityType;

        /** MapEntity x. */
        public x: number;

        /** MapEntity y. */
        public y: number;

        /** MapEntity path. */
        public path: proto.IMapPoint[];

        /** MapEntity roleId. */
        public roleId: (number|Long);

        /** MapEntity sectorId. */
        public sectorId: number;

        /** MapEntity heroId. */
        public heroId: number;

        /** MapEntity monsterId. */
        public monsterId: number;

        /** MapEntity itemId. */
        public itemId: number;

        /** MapEntity itemNum. */
        public itemNum: number;

        /** MapEntity name. */
        public name: string;

        /** MapEntity level. */
        public level: number;

        /** MapEntity hp. */
        public hp: number;

        /** MapEntity hpMax. */
        public hpMax: number;

        /** MapEntity titleId. */
        public titleId: number;

        /** MapEntity weaponId. */
        public weaponId: number;

        /** MapEntity teamId. */
        public teamId: (number|Long);

        /** MapEntity stunned. */
        public stunned: boolean;

        /** MapEntity shield. */
        public shield: number;

        /** MapEntity stateFlags. */
        public stateFlags: number;

        /** MapEntity moveSpeed. */
        public moveSpeed: number;

        /** MapEntity buffs. */
        public buffs: proto.IMapBuffSnapshot[];

        /** MapEntity ownerEntityId. */
        public ownerEntityId: number;

        /** MapEntity shieldMax. */
        public shieldMax: number;

        /** MapEntity summonId. */
        public summonId: number;

        /**
         * Creates a new MapEntity instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapEntity instance
         */
        public static create(properties?: proto.IMapEntity): proto.MapEntity;

        /**
         * Encodes the specified MapEntity message. Does not implicitly {@link proto.MapEntity.verify|verify} messages.
         * @param message MapEntity message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapEntity, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapEntity message, length delimited. Does not implicitly {@link proto.MapEntity.verify|verify} messages.
         * @param message MapEntity message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapEntity, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapEntity message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapEntity
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapEntity;

        /**
         * Decodes a MapEntity message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapEntity
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapEntity;

        /**
         * Verifies a MapEntity message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapEntity message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapEntity
         */
        public static fromObject(object: { [k: string]: any }): proto.MapEntity;

        /**
         * Creates a plain object from a MapEntity message. Also converts values to other types if specified.
         * @param message MapEntity
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapEntity, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapEntity to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapEntity
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillHitEffect. */
    interface ISkillHitEffect {

        /** SkillHitEffect targetEntityId */
        targetEntityId?: (number|null);

        /** SkillHitEffect value */
        value?: (number|null);

        /** SkillHitEffect isHeal */
        isHeal?: (boolean|null);

        /** SkillHitEffect hpAfter */
        hpAfter?: (number|null);

        /** SkillHitEffect killed */
        killed?: (boolean|null);

        /** SkillHitEffect isCrit */
        isCrit?: (boolean|null);

        /** SkillHitEffect isDodge */
        isDodge?: (boolean|null);

        /** SkillHitEffect lifesteal */
        lifesteal?: (number|null);

        /** SkillHitEffect absorbed */
        absorbed?: (number|null);

        /** SkillHitEffect isImmune */
        isImmune?: (boolean|null);

        /** SkillHitEffect isReflect */
        isReflect?: (boolean|null);

        /** SkillHitEffect damageType */
        damageType?: (number|null);

        /** SkillHitEffect sourceEntityId */
        sourceEntityId?: (number|null);
    }

    /** Represents a SkillHitEffect. */
    class SkillHitEffect implements ISkillHitEffect {

        /**
         * Constructs a new SkillHitEffect.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillHitEffect);

        /** SkillHitEffect targetEntityId. */
        public targetEntityId: number;

        /** SkillHitEffect value. */
        public value: number;

        /** SkillHitEffect isHeal. */
        public isHeal: boolean;

        /** SkillHitEffect hpAfter. */
        public hpAfter: number;

        /** SkillHitEffect killed. */
        public killed: boolean;

        /** SkillHitEffect isCrit. */
        public isCrit: boolean;

        /** SkillHitEffect isDodge. */
        public isDodge: boolean;

        /** SkillHitEffect lifesteal. */
        public lifesteal: number;

        /** SkillHitEffect absorbed. */
        public absorbed: number;

        /** SkillHitEffect isImmune. */
        public isImmune: boolean;

        /** SkillHitEffect isReflect. */
        public isReflect: boolean;

        /** SkillHitEffect damageType. */
        public damageType: number;

        /** SkillHitEffect sourceEntityId. */
        public sourceEntityId: number;

        /**
         * Creates a new SkillHitEffect instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillHitEffect instance
         */
        public static create(properties?: proto.ISkillHitEffect): proto.SkillHitEffect;

        /**
         * Encodes the specified SkillHitEffect message. Does not implicitly {@link proto.SkillHitEffect.verify|verify} messages.
         * @param message SkillHitEffect message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillHitEffect, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillHitEffect message, length delimited. Does not implicitly {@link proto.SkillHitEffect.verify|verify} messages.
         * @param message SkillHitEffect message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillHitEffect, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillHitEffect message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillHitEffect
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillHitEffect;

        /**
         * Decodes a SkillHitEffect message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillHitEffect
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillHitEffect;

        /**
         * Verifies a SkillHitEffect message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillHitEffect message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillHitEffect
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillHitEffect;

        /**
         * Creates a plain object from a SkillHitEffect message. Also converts values to other types if specified.
         * @param message SkillHitEffect
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillHitEffect, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillHitEffect to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillHitEffect
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BossDamageEntry. */
    interface IBossDamageEntry {

        /** BossDamageEntry roleId */
        roleId?: (number|Long|null);

        /** BossDamageEntry sectorId */
        sectorId?: (number|null);

        /** BossDamageEntry nickname */
        nickname?: (string|null);

        /** BossDamageEntry damage */
        damage?: (number|Long|null);
    }

    /** Represents a BossDamageEntry. */
    class BossDamageEntry implements IBossDamageEntry {

        /**
         * Constructs a new BossDamageEntry.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBossDamageEntry);

        /** BossDamageEntry roleId. */
        public roleId: (number|Long);

        /** BossDamageEntry sectorId. */
        public sectorId: number;

        /** BossDamageEntry nickname. */
        public nickname: string;

        /** BossDamageEntry damage. */
        public damage: (number|Long);

        /**
         * Creates a new BossDamageEntry instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BossDamageEntry instance
         */
        public static create(properties?: proto.IBossDamageEntry): proto.BossDamageEntry;

        /**
         * Encodes the specified BossDamageEntry message. Does not implicitly {@link proto.BossDamageEntry.verify|verify} messages.
         * @param message BossDamageEntry message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBossDamageEntry, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BossDamageEntry message, length delimited. Does not implicitly {@link proto.BossDamageEntry.verify|verify} messages.
         * @param message BossDamageEntry message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBossDamageEntry, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BossDamageEntry message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BossDamageEntry
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BossDamageEntry;

        /**
         * Decodes a BossDamageEntry message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BossDamageEntry
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BossDamageEntry;

        /**
         * Verifies a BossDamageEntry message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BossDamageEntry message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BossDamageEntry
         */
        public static fromObject(object: { [k: string]: any }): proto.BossDamageEntry;

        /**
         * Creates a plain object from a BossDamageEntry message. Also converts values to other types if specified.
         * @param message BossDamageEntry
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BossDamageEntry, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BossDamageEntry to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BossDamageEntry
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** MapLineLoad enum. */
    enum MapLineLoad {
        LineLoadLight = 0,
        LineLoadHeavy = 1,
        LineLoadFull = 2
    }

    /** BuffChangeOp enum. */
    enum BuffChangeOp {
        BuffOpAdd = 0,
        BuffOpUpdate = 1,
        BuffOpRemove = 2
    }

    /** Properties of a MapBuffChange. */
    interface IMapBuffChange {

        /** MapBuffChange op */
        op?: (proto.BuffChangeOp|null);

        /** MapBuffChange buffInstanceId */
        buffInstanceId?: (number|null);

        /** MapBuffChange buffConfigId */
        buffConfigId?: (number|null);

        /** MapBuffChange layer */
        layer?: (number|null);

        /** MapBuffChange expireAtMillis */
        expireAtMillis?: (number|Long|null);

        /** MapBuffChange sourceEntityId */
        sourceEntityId?: (number|null);

        /** MapBuffChange durationMs */
        durationMs?: (number|null);

        /** MapBuffChange removeReason */
        removeReason?: (string|null);
    }

    /** Represents a MapBuffChange. */
    class MapBuffChange implements IMapBuffChange {

        /**
         * Constructs a new MapBuffChange.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapBuffChange);

        /** MapBuffChange op. */
        public op: proto.BuffChangeOp;

        /** MapBuffChange buffInstanceId. */
        public buffInstanceId: number;

        /** MapBuffChange buffConfigId. */
        public buffConfigId: number;

        /** MapBuffChange layer. */
        public layer: number;

        /** MapBuffChange expireAtMillis. */
        public expireAtMillis: (number|Long);

        /** MapBuffChange sourceEntityId. */
        public sourceEntityId: number;

        /** MapBuffChange durationMs. */
        public durationMs: number;

        /** MapBuffChange removeReason. */
        public removeReason: string;

        /**
         * Creates a new MapBuffChange instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapBuffChange instance
         */
        public static create(properties?: proto.IMapBuffChange): proto.MapBuffChange;

        /**
         * Encodes the specified MapBuffChange message. Does not implicitly {@link proto.MapBuffChange.verify|verify} messages.
         * @param message MapBuffChange message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapBuffChange, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapBuffChange message, length delimited. Does not implicitly {@link proto.MapBuffChange.verify|verify} messages.
         * @param message MapBuffChange message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapBuffChange, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapBuffChange message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapBuffChange
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapBuffChange;

        /**
         * Decodes a MapBuffChange message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapBuffChange
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapBuffChange;

        /**
         * Verifies a MapBuffChange message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapBuffChange message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapBuffChange
         */
        public static fromObject(object: { [k: string]: any }): proto.MapBuffChange;

        /**
         * Creates a plain object from a MapBuffChange message. Also converts values to other types if specified.
         * @param message MapBuffChange
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapBuffChange, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapBuffChange to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapBuffChange
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapBuffSnapshot. */
    interface IMapBuffSnapshot {

        /** MapBuffSnapshot buffInstanceId */
        buffInstanceId?: (number|null);

        /** MapBuffSnapshot buffConfigId */
        buffConfigId?: (number|null);

        /** MapBuffSnapshot layer */
        layer?: (number|null);

        /** MapBuffSnapshot expireAtMillis */
        expireAtMillis?: (number|Long|null);

        /** MapBuffSnapshot sourceEntityId */
        sourceEntityId?: (number|null);

        /** MapBuffSnapshot durationMs */
        durationMs?: (number|null);
    }

    /** Represents a MapBuffSnapshot. */
    class MapBuffSnapshot implements IMapBuffSnapshot {

        /**
         * Constructs a new MapBuffSnapshot.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapBuffSnapshot);

        /** MapBuffSnapshot buffInstanceId. */
        public buffInstanceId: number;

        /** MapBuffSnapshot buffConfigId. */
        public buffConfigId: number;

        /** MapBuffSnapshot layer. */
        public layer: number;

        /** MapBuffSnapshot expireAtMillis. */
        public expireAtMillis: (number|Long);

        /** MapBuffSnapshot sourceEntityId. */
        public sourceEntityId: number;

        /** MapBuffSnapshot durationMs. */
        public durationMs: number;

        /**
         * Creates a new MapBuffSnapshot instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapBuffSnapshot instance
         */
        public static create(properties?: proto.IMapBuffSnapshot): proto.MapBuffSnapshot;

        /**
         * Encodes the specified MapBuffSnapshot message. Does not implicitly {@link proto.MapBuffSnapshot.verify|verify} messages.
         * @param message MapBuffSnapshot message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapBuffSnapshot, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapBuffSnapshot message, length delimited. Does not implicitly {@link proto.MapBuffSnapshot.verify|verify} messages.
         * @param message MapBuffSnapshot message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapBuffSnapshot, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapBuffSnapshot message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapBuffSnapshot
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapBuffSnapshot;

        /**
         * Decodes a MapBuffSnapshot message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapBuffSnapshot
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapBuffSnapshot;

        /**
         * Verifies a MapBuffSnapshot message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapBuffSnapshot message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapBuffSnapshot
         */
        public static fromObject(object: { [k: string]: any }): proto.MapBuffSnapshot;

        /**
         * Creates a plain object from a MapBuffSnapshot message. Also converts values to other types if specified.
         * @param message MapBuffSnapshot
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapBuffSnapshot, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapBuffSnapshot to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapBuffSnapshot
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** SkillEffectKind enum. */
    enum SkillEffectKind {
        FxNone = 0,
        FxProjectile = 1,
        FxChannelStart = 2,
        FxChannelEnd = 3,
        FxZoneSpawn = 4,
        FxZoneEnd = 5,
        FxTrapSpawn = 6,
        FxTrapTrigger = 7,
        FxTrapEnd = 8,
        FxChain = 9,
        FxDisplace = 10,
        FxBurst = 11,
        FxPreCast = 12,
        FxCastCancel = 13
    }

    /** Properties of an EntityNumericState. */
    interface IEntityNumericState {

        /** EntityNumericState entityId */
        entityId?: (number|null);

        /** EntityNumericState shield */
        shield?: (number|null);

        /** EntityNumericState shieldMax */
        shieldMax?: (number|null);

        /** EntityNumericState stateFlags */
        stateFlags?: (number|null);

        /** EntityNumericState moveSpeed */
        moveSpeed?: (number|null);

        /** EntityNumericState hp */
        hp?: (number|null);

        /** EntityNumericState hpMax */
        hpMax?: (number|null);

        /** EntityNumericState mp */
        mp?: (number|null);

        /** EntityNumericState mpMax */
        mpMax?: (number|null);
    }

    /** Represents an EntityNumericState. */
    class EntityNumericState implements IEntityNumericState {

        /**
         * Constructs a new EntityNumericState.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IEntityNumericState);

        /** EntityNumericState entityId. */
        public entityId: number;

        /** EntityNumericState shield. */
        public shield: number;

        /** EntityNumericState shieldMax. */
        public shieldMax: number;

        /** EntityNumericState stateFlags. */
        public stateFlags: number;

        /** EntityNumericState moveSpeed. */
        public moveSpeed: number;

        /** EntityNumericState hp. */
        public hp: number;

        /** EntityNumericState hpMax. */
        public hpMax: number;

        /** EntityNumericState mp. */
        public mp: number;

        /** EntityNumericState mpMax. */
        public mpMax: number;

        /**
         * Creates a new EntityNumericState instance using the specified properties.
         * @param [properties] Properties to set
         * @returns EntityNumericState instance
         */
        public static create(properties?: proto.IEntityNumericState): proto.EntityNumericState;

        /**
         * Encodes the specified EntityNumericState message. Does not implicitly {@link proto.EntityNumericState.verify|verify} messages.
         * @param message EntityNumericState message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IEntityNumericState, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified EntityNumericState message, length delimited. Does not implicitly {@link proto.EntityNumericState.verify|verify} messages.
         * @param message EntityNumericState message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IEntityNumericState, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an EntityNumericState message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns EntityNumericState
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.EntityNumericState;

        /**
         * Decodes an EntityNumericState message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns EntityNumericState
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.EntityNumericState;

        /**
         * Verifies an EntityNumericState message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an EntityNumericState message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns EntityNumericState
         */
        public static fromObject(object: { [k: string]: any }): proto.EntityNumericState;

        /**
         * Creates a plain object from an EntityNumericState message. Also converts values to other types if specified.
         * @param message EntityNumericState
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.EntityNumericState, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this EntityNumericState to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for EntityNumericState
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a NumericValue. */
    interface INumericValue {

        /** NumericValue name */
        name?: (string|null);

        /** NumericValue value */
        value?: (number|null);
    }

    /** Represents a NumericValue. */
    class NumericValue implements INumericValue {

        /**
         * Constructs a new NumericValue.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.INumericValue);

        /** NumericValue name. */
        public name: string;

        /** NumericValue value. */
        public value: number;

        /**
         * Creates a new NumericValue instance using the specified properties.
         * @param [properties] Properties to set
         * @returns NumericValue instance
         */
        public static create(properties?: proto.INumericValue): proto.NumericValue;

        /**
         * Encodes the specified NumericValue message. Does not implicitly {@link proto.NumericValue.verify|verify} messages.
         * @param message NumericValue message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.INumericValue, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified NumericValue message, length delimited. Does not implicitly {@link proto.NumericValue.verify|verify} messages.
         * @param message NumericValue message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.INumericValue, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a NumericValue message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns NumericValue
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.NumericValue;

        /**
         * Decodes a NumericValue message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns NumericValue
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.NumericValue;

        /**
         * Verifies a NumericValue message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a NumericValue message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns NumericValue
         */
        public static fromObject(object: { [k: string]: any }): proto.NumericValue;

        /**
         * Creates a plain object from a NumericValue message. Also converts values to other types if specified.
         * @param message NumericValue
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.NumericValue, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this NumericValue to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for NumericValue
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillRuntimeInfo. */
    interface ISkillRuntimeInfo {

        /** SkillRuntimeInfo skillId */
        skillId?: (number|null);

        /** SkillRuntimeInfo cdEndMillis */
        cdEndMillis?: (number|Long|null);

        /** SkillRuntimeInfo charges */
        charges?: (number|null);

        /** SkillRuntimeInfo chargeRecoverEndMillis */
        chargeRecoverEndMillis?: (number|Long|null);
    }

    /** Represents a SkillRuntimeInfo. */
    class SkillRuntimeInfo implements ISkillRuntimeInfo {

        /**
         * Constructs a new SkillRuntimeInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillRuntimeInfo);

        /** SkillRuntimeInfo skillId. */
        public skillId: number;

        /** SkillRuntimeInfo cdEndMillis. */
        public cdEndMillis: (number|Long);

        /** SkillRuntimeInfo charges. */
        public charges: number;

        /** SkillRuntimeInfo chargeRecoverEndMillis. */
        public chargeRecoverEndMillis: (number|Long);

        /**
         * Creates a new SkillRuntimeInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillRuntimeInfo instance
         */
        public static create(properties?: proto.ISkillRuntimeInfo): proto.SkillRuntimeInfo;

        /**
         * Encodes the specified SkillRuntimeInfo message. Does not implicitly {@link proto.SkillRuntimeInfo.verify|verify} messages.
         * @param message SkillRuntimeInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillRuntimeInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillRuntimeInfo message, length delimited. Does not implicitly {@link proto.SkillRuntimeInfo.verify|verify} messages.
         * @param message SkillRuntimeInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillRuntimeInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillRuntimeInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillRuntimeInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillRuntimeInfo;

        /**
         * Decodes a SkillRuntimeInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillRuntimeInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillRuntimeInfo;

        /**
         * Verifies a SkillRuntimeInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillRuntimeInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillRuntimeInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillRuntimeInfo;

        /**
         * Creates a plain object from a SkillRuntimeInfo message. Also converts values to other types if specified.
         * @param message SkillRuntimeInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillRuntimeInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillRuntimeInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillRuntimeInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MapLineInfo. */
    interface IMapLineInfo {

        /** MapLineInfo lineId */
        lineId?: (number|null);

        /** MapLineInfo playerCount */
        playerCount?: (number|null);

        /** MapLineInfo maxPlayers */
        maxPlayers?: (number|null);

        /** MapLineInfo load */
        load?: (proto.MapLineLoad|null);

        /** MapLineInfo hasBoss */
        hasBoss?: (boolean|null);

        /** MapLineInfo bossAlive */
        bossAlive?: (boolean|null);

        /** MapLineInfo bossName */
        bossName?: (string|null);

        /** MapLineInfo bossRespawnAtMillis */
        bossRespawnAtMillis?: (number|Long|null);
    }

    /** Represents a MapLineInfo. */
    class MapLineInfo implements IMapLineInfo {

        /**
         * Constructs a new MapLineInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMapLineInfo);

        /** MapLineInfo lineId. */
        public lineId: number;

        /** MapLineInfo playerCount. */
        public playerCount: number;

        /** MapLineInfo maxPlayers. */
        public maxPlayers: number;

        /** MapLineInfo load. */
        public load: proto.MapLineLoad;

        /** MapLineInfo hasBoss. */
        public hasBoss: boolean;

        /** MapLineInfo bossAlive. */
        public bossAlive: boolean;

        /** MapLineInfo bossName. */
        public bossName: string;

        /** MapLineInfo bossRespawnAtMillis. */
        public bossRespawnAtMillis: (number|Long);

        /**
         * Creates a new MapLineInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MapLineInfo instance
         */
        public static create(properties?: proto.IMapLineInfo): proto.MapLineInfo;

        /**
         * Encodes the specified MapLineInfo message. Does not implicitly {@link proto.MapLineInfo.verify|verify} messages.
         * @param message MapLineInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMapLineInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MapLineInfo message, length delimited. Does not implicitly {@link proto.MapLineInfo.verify|verify} messages.
         * @param message MapLineInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMapLineInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MapLineInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MapLineInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MapLineInfo;

        /**
         * Decodes a MapLineInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MapLineInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MapLineInfo;

        /**
         * Verifies a MapLineInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MapLineInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MapLineInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.MapLineInfo;

        /**
         * Creates a plain object from a MapLineInfo message. Also converts values to other types if specified.
         * @param message MapLineInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MapLineInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MapLineInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MapLineInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RankListReq. */
    interface IRankListReq {

        /** RankListReq rankId */
        rankId?: (number|null);

        /** RankListReq limit */
        limit?: (number|null);
    }

    /** Represents a RankListReq. */
    class RankListReq implements IRankListReq {

        /**
         * Constructs a new RankListReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRankListReq);

        /** RankListReq rankId. */
        public rankId: number;

        /** RankListReq limit. */
        public limit: number;

        /**
         * Creates a new RankListReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RankListReq instance
         */
        public static create(properties?: proto.IRankListReq): proto.RankListReq;

        /**
         * Encodes the specified RankListReq message. Does not implicitly {@link proto.RankListReq.verify|verify} messages.
         * @param message RankListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRankListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RankListReq message, length delimited. Does not implicitly {@link proto.RankListReq.verify|verify} messages.
         * @param message RankListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRankListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RankListReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RankListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RankListReq;

        /**
         * Decodes a RankListReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RankListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RankListReq;

        /**
         * Verifies a RankListReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RankListReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RankListReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RankListReq;

        /**
         * Creates a plain object from a RankListReq message. Also converts values to other types if specified.
         * @param message RankListReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RankListReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RankListReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RankListReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RankListResp. */
    interface IRankListResp {

        /** RankListResp code */
        code?: (proto.ErrorCode|null);

        /** RankListResp rankId */
        rankId?: (number|null);

        /** RankListResp rankName */
        rankName?: (string|null);

        /** RankListResp sectorId */
        sectorId?: (number|null);

        /** RankListResp entries */
        entries?: (proto.IRankEntry[]|null);

        /** RankListResp myEntry */
        myEntry?: (proto.IRankEntry|null);

        /** RankListResp updatedAtMillis */
        updatedAtMillis?: (number|Long|null);
    }

    /** Represents a RankListResp. */
    class RankListResp implements IRankListResp {

        /**
         * Constructs a new RankListResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRankListResp);

        /** RankListResp code. */
        public code: proto.ErrorCode;

        /** RankListResp rankId. */
        public rankId: number;

        /** RankListResp rankName. */
        public rankName: string;

        /** RankListResp sectorId. */
        public sectorId: number;

        /** RankListResp entries. */
        public entries: proto.IRankEntry[];

        /** RankListResp myEntry. */
        public myEntry?: (proto.IRankEntry|null);

        /** RankListResp updatedAtMillis. */
        public updatedAtMillis: (number|Long);

        /**
         * Creates a new RankListResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RankListResp instance
         */
        public static create(properties?: proto.IRankListResp): proto.RankListResp;

        /**
         * Encodes the specified RankListResp message. Does not implicitly {@link proto.RankListResp.verify|verify} messages.
         * @param message RankListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRankListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RankListResp message, length delimited. Does not implicitly {@link proto.RankListResp.verify|verify} messages.
         * @param message RankListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRankListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RankListResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RankListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RankListResp;

        /**
         * Decodes a RankListResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RankListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RankListResp;

        /**
         * Verifies a RankListResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RankListResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RankListResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RankListResp;

        /**
         * Creates a plain object from a RankListResp message. Also converts values to other types if specified.
         * @param message RankListResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RankListResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RankListResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RankListResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RankEntry. */
    interface IRankEntry {

        /** RankEntry rank */
        rank?: (number|null);

        /** RankEntry roleId */
        roleId?: (number|Long|null);

        /** RankEntry nickname */
        nickname?: (string|null);

        /** RankEntry heroId */
        heroId?: (number|null);

        /** RankEntry level */
        level?: (number|null);

        /** RankEntry power */
        power?: (number|null);

        /** RankEntry value */
        value?: (number|Long|null);

        /** RankEntry titleId */
        titleId?: (number|null);
    }

    /** Represents a RankEntry. */
    class RankEntry implements IRankEntry {

        /**
         * Constructs a new RankEntry.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRankEntry);

        /** RankEntry rank. */
        public rank: number;

        /** RankEntry roleId. */
        public roleId: (number|Long);

        /** RankEntry nickname. */
        public nickname: string;

        /** RankEntry heroId. */
        public heroId: number;

        /** RankEntry level. */
        public level: number;

        /** RankEntry power. */
        public power: number;

        /** RankEntry value. */
        public value: (number|Long);

        /** RankEntry titleId. */
        public titleId: number;

        /**
         * Creates a new RankEntry instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RankEntry instance
         */
        public static create(properties?: proto.IRankEntry): proto.RankEntry;

        /**
         * Encodes the specified RankEntry message. Does not implicitly {@link proto.RankEntry.verify|verify} messages.
         * @param message RankEntry message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRankEntry, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RankEntry message, length delimited. Does not implicitly {@link proto.RankEntry.verify|verify} messages.
         * @param message RankEntry message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRankEntry, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RankEntry message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RankEntry
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RankEntry;

        /**
         * Decodes a RankEntry message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RankEntry
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RankEntry;

        /**
         * Verifies a RankEntry message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RankEntry message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RankEntry
         */
        public static fromObject(object: { [k: string]: any }): proto.RankEntry;

        /**
         * Creates a plain object from a RankEntry message. Also converts values to other types if specified.
         * @param message RankEntry
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RankEntry, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RankEntry to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RankEntry
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagSwapPosReq. */
    interface IBagSwapPosReq {

        /** BagSwapPosReq index1 */
        index1?: (number|null);

        /** BagSwapPosReq index2 */
        index2?: (number|null);
    }

    /** Represents a BagSwapPosReq. */
    class BagSwapPosReq implements IBagSwapPosReq {

        /**
         * Constructs a new BagSwapPosReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagSwapPosReq);

        /** BagSwapPosReq index1. */
        public index1: number;

        /** BagSwapPosReq index2. */
        public index2: number;

        /**
         * Creates a new BagSwapPosReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagSwapPosReq instance
         */
        public static create(properties?: proto.IBagSwapPosReq): proto.BagSwapPosReq;

        /**
         * Encodes the specified BagSwapPosReq message. Does not implicitly {@link proto.BagSwapPosReq.verify|verify} messages.
         * @param message BagSwapPosReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagSwapPosReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagSwapPosReq message, length delimited. Does not implicitly {@link proto.BagSwapPosReq.verify|verify} messages.
         * @param message BagSwapPosReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagSwapPosReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagSwapPosReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagSwapPosReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagSwapPosReq;

        /**
         * Decodes a BagSwapPosReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagSwapPosReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagSwapPosReq;

        /**
         * Verifies a BagSwapPosReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagSwapPosReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagSwapPosReq
         */
        public static fromObject(object: { [k: string]: any }): proto.BagSwapPosReq;

        /**
         * Creates a plain object from a BagSwapPosReq message. Also converts values to other types if specified.
         * @param message BagSwapPosReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagSwapPosReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagSwapPosReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagSwapPosReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagSwapPosResp. */
    interface IBagSwapPosResp {

        /** BagSwapPosResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a BagSwapPosResp. */
    class BagSwapPosResp implements IBagSwapPosResp {

        /**
         * Constructs a new BagSwapPosResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagSwapPosResp);

        /** BagSwapPosResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new BagSwapPosResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagSwapPosResp instance
         */
        public static create(properties?: proto.IBagSwapPosResp): proto.BagSwapPosResp;

        /**
         * Encodes the specified BagSwapPosResp message. Does not implicitly {@link proto.BagSwapPosResp.verify|verify} messages.
         * @param message BagSwapPosResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagSwapPosResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagSwapPosResp message, length delimited. Does not implicitly {@link proto.BagSwapPosResp.verify|verify} messages.
         * @param message BagSwapPosResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagSwapPosResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagSwapPosResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagSwapPosResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagSwapPosResp;

        /**
         * Decodes a BagSwapPosResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagSwapPosResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagSwapPosResp;

        /**
         * Verifies a BagSwapPosResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagSwapPosResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagSwapPosResp
         */
        public static fromObject(object: { [k: string]: any }): proto.BagSwapPosResp;

        /**
         * Creates a plain object from a BagSwapPosResp message. Also converts values to other types if specified.
         * @param message BagSwapPosResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagSwapPosResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagSwapPosResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagSwapPosResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagEquipItemReq. */
    interface IBagEquipItemReq {

        /** BagEquipItemReq index */
        index?: (number|null);

        /** BagEquipItemReq itemType */
        itemType?: (number|null);
    }

    /** Represents a BagEquipItemReq. */
    class BagEquipItemReq implements IBagEquipItemReq {

        /**
         * Constructs a new BagEquipItemReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagEquipItemReq);

        /** BagEquipItemReq index. */
        public index: number;

        /** BagEquipItemReq itemType. */
        public itemType: number;

        /**
         * Creates a new BagEquipItemReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagEquipItemReq instance
         */
        public static create(properties?: proto.IBagEquipItemReq): proto.BagEquipItemReq;

        /**
         * Encodes the specified BagEquipItemReq message. Does not implicitly {@link proto.BagEquipItemReq.verify|verify} messages.
         * @param message BagEquipItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagEquipItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagEquipItemReq message, length delimited. Does not implicitly {@link proto.BagEquipItemReq.verify|verify} messages.
         * @param message BagEquipItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagEquipItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagEquipItemReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagEquipItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagEquipItemReq;

        /**
         * Decodes a BagEquipItemReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagEquipItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagEquipItemReq;

        /**
         * Verifies a BagEquipItemReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagEquipItemReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagEquipItemReq
         */
        public static fromObject(object: { [k: string]: any }): proto.BagEquipItemReq;

        /**
         * Creates a plain object from a BagEquipItemReq message. Also converts values to other types if specified.
         * @param message BagEquipItemReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagEquipItemReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagEquipItemReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagEquipItemReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagEquipItemResp. */
    interface IBagEquipItemResp {

        /** BagEquipItemResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a BagEquipItemResp. */
    class BagEquipItemResp implements IBagEquipItemResp {

        /**
         * Constructs a new BagEquipItemResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagEquipItemResp);

        /** BagEquipItemResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new BagEquipItemResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagEquipItemResp instance
         */
        public static create(properties?: proto.IBagEquipItemResp): proto.BagEquipItemResp;

        /**
         * Encodes the specified BagEquipItemResp message. Does not implicitly {@link proto.BagEquipItemResp.verify|verify} messages.
         * @param message BagEquipItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagEquipItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagEquipItemResp message, length delimited. Does not implicitly {@link proto.BagEquipItemResp.verify|verify} messages.
         * @param message BagEquipItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagEquipItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagEquipItemResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagEquipItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagEquipItemResp;

        /**
         * Decodes a BagEquipItemResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagEquipItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagEquipItemResp;

        /**
         * Verifies a BagEquipItemResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagEquipItemResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagEquipItemResp
         */
        public static fromObject(object: { [k: string]: any }): proto.BagEquipItemResp;

        /**
         * Creates a plain object from a BagEquipItemResp message. Also converts values to other types if specified.
         * @param message BagEquipItemResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagEquipItemResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagEquipItemResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagEquipItemResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagDeleteItemReq. */
    interface IBagDeleteItemReq {

        /** BagDeleteItemReq index */
        index?: (number|null);
    }

    /** Represents a BagDeleteItemReq. */
    class BagDeleteItemReq implements IBagDeleteItemReq {

        /**
         * Constructs a new BagDeleteItemReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagDeleteItemReq);

        /** BagDeleteItemReq index. */
        public index: number;

        /**
         * Creates a new BagDeleteItemReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagDeleteItemReq instance
         */
        public static create(properties?: proto.IBagDeleteItemReq): proto.BagDeleteItemReq;

        /**
         * Encodes the specified BagDeleteItemReq message. Does not implicitly {@link proto.BagDeleteItemReq.verify|verify} messages.
         * @param message BagDeleteItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagDeleteItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagDeleteItemReq message, length delimited. Does not implicitly {@link proto.BagDeleteItemReq.verify|verify} messages.
         * @param message BagDeleteItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagDeleteItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagDeleteItemReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagDeleteItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagDeleteItemReq;

        /**
         * Decodes a BagDeleteItemReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagDeleteItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagDeleteItemReq;

        /**
         * Verifies a BagDeleteItemReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagDeleteItemReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagDeleteItemReq
         */
        public static fromObject(object: { [k: string]: any }): proto.BagDeleteItemReq;

        /**
         * Creates a plain object from a BagDeleteItemReq message. Also converts values to other types if specified.
         * @param message BagDeleteItemReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagDeleteItemReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagDeleteItemReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagDeleteItemReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagDeleteItemResp. */
    interface IBagDeleteItemResp {

        /** BagDeleteItemResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a BagDeleteItemResp. */
    class BagDeleteItemResp implements IBagDeleteItemResp {

        /**
         * Constructs a new BagDeleteItemResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagDeleteItemResp);

        /** BagDeleteItemResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new BagDeleteItemResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagDeleteItemResp instance
         */
        public static create(properties?: proto.IBagDeleteItemResp): proto.BagDeleteItemResp;

        /**
         * Encodes the specified BagDeleteItemResp message. Does not implicitly {@link proto.BagDeleteItemResp.verify|verify} messages.
         * @param message BagDeleteItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagDeleteItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagDeleteItemResp message, length delimited. Does not implicitly {@link proto.BagDeleteItemResp.verify|verify} messages.
         * @param message BagDeleteItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagDeleteItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagDeleteItemResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagDeleteItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagDeleteItemResp;

        /**
         * Decodes a BagDeleteItemResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagDeleteItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagDeleteItemResp;

        /**
         * Verifies a BagDeleteItemResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagDeleteItemResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagDeleteItemResp
         */
        public static fromObject(object: { [k: string]: any }): proto.BagDeleteItemResp;

        /**
         * Creates a plain object from a BagDeleteItemResp message. Also converts values to other types if specified.
         * @param message BagDeleteItemResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagDeleteItemResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagDeleteItemResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagDeleteItemResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagDropItemReq. */
    interface IBagDropItemReq {

        /** BagDropItemReq index */
        index?: (number|null);
    }

    /** Represents a BagDropItemReq. */
    class BagDropItemReq implements IBagDropItemReq {

        /**
         * Constructs a new BagDropItemReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagDropItemReq);

        /** BagDropItemReq index. */
        public index: number;

        /**
         * Creates a new BagDropItemReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagDropItemReq instance
         */
        public static create(properties?: proto.IBagDropItemReq): proto.BagDropItemReq;

        /**
         * Encodes the specified BagDropItemReq message. Does not implicitly {@link proto.BagDropItemReq.verify|verify} messages.
         * @param message BagDropItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagDropItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagDropItemReq message, length delimited. Does not implicitly {@link proto.BagDropItemReq.verify|verify} messages.
         * @param message BagDropItemReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagDropItemReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagDropItemReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagDropItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagDropItemReq;

        /**
         * Decodes a BagDropItemReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagDropItemReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagDropItemReq;

        /**
         * Verifies a BagDropItemReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagDropItemReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagDropItemReq
         */
        public static fromObject(object: { [k: string]: any }): proto.BagDropItemReq;

        /**
         * Creates a plain object from a BagDropItemReq message. Also converts values to other types if specified.
         * @param message BagDropItemReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagDropItemReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagDropItemReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagDropItemReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a BagDropItemResp. */
    interface IBagDropItemResp {

        /** BagDropItemResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a BagDropItemResp. */
    class BagDropItemResp implements IBagDropItemResp {

        /**
         * Constructs a new BagDropItemResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IBagDropItemResp);

        /** BagDropItemResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new BagDropItemResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns BagDropItemResp instance
         */
        public static create(properties?: proto.IBagDropItemResp): proto.BagDropItemResp;

        /**
         * Encodes the specified BagDropItemResp message. Does not implicitly {@link proto.BagDropItemResp.verify|verify} messages.
         * @param message BagDropItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IBagDropItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified BagDropItemResp message, length delimited. Does not implicitly {@link proto.BagDropItemResp.verify|verify} messages.
         * @param message BagDropItemResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IBagDropItemResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a BagDropItemResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns BagDropItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.BagDropItemResp;

        /**
         * Decodes a BagDropItemResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns BagDropItemResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.BagDropItemResp;

        /**
         * Verifies a BagDropItemResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a BagDropItemResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns BagDropItemResp
         */
        public static fromObject(object: { [k: string]: any }): proto.BagDropItemResp;

        /**
         * Creates a plain object from a BagDropItemResp message. Also converts values to other types if specified.
         * @param message BagDropItemResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.BagDropItemResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this BagDropItemResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for BagDropItemResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a UsePotionReq. */
    interface IUsePotionReq {

        /** UsePotionReq isHp */
        isHp?: (boolean|null);
    }

    /** Represents a UsePotionReq. */
    class UsePotionReq implements IUsePotionReq {

        /**
         * Constructs a new UsePotionReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IUsePotionReq);

        /** UsePotionReq isHp. */
        public isHp: boolean;

        /**
         * Creates a new UsePotionReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns UsePotionReq instance
         */
        public static create(properties?: proto.IUsePotionReq): proto.UsePotionReq;

        /**
         * Encodes the specified UsePotionReq message. Does not implicitly {@link proto.UsePotionReq.verify|verify} messages.
         * @param message UsePotionReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IUsePotionReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified UsePotionReq message, length delimited. Does not implicitly {@link proto.UsePotionReq.verify|verify} messages.
         * @param message UsePotionReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IUsePotionReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a UsePotionReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns UsePotionReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.UsePotionReq;

        /**
         * Decodes a UsePotionReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns UsePotionReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.UsePotionReq;

        /**
         * Verifies a UsePotionReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a UsePotionReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns UsePotionReq
         */
        public static fromObject(object: { [k: string]: any }): proto.UsePotionReq;

        /**
         * Creates a plain object from a UsePotionReq message. Also converts values to other types if specified.
         * @param message UsePotionReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.UsePotionReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this UsePotionReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for UsePotionReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a UsePotionResp. */
    interface IUsePotionResp {

        /** UsePotionResp code */
        code?: (proto.ErrorCode|null);

        /** UsePotionResp recover */
        recover?: (number|null);
    }

    /** Represents a UsePotionResp. */
    class UsePotionResp implements IUsePotionResp {

        /**
         * Constructs a new UsePotionResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IUsePotionResp);

        /** UsePotionResp code. */
        public code: proto.ErrorCode;

        /** UsePotionResp recover. */
        public recover: number;

        /**
         * Creates a new UsePotionResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns UsePotionResp instance
         */
        public static create(properties?: proto.IUsePotionResp): proto.UsePotionResp;

        /**
         * Encodes the specified UsePotionResp message. Does not implicitly {@link proto.UsePotionResp.verify|verify} messages.
         * @param message UsePotionResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IUsePotionResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified UsePotionResp message, length delimited. Does not implicitly {@link proto.UsePotionResp.verify|verify} messages.
         * @param message UsePotionResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IUsePotionResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a UsePotionResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns UsePotionResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.UsePotionResp;

        /**
         * Decodes a UsePotionResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns UsePotionResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.UsePotionResp;

        /**
         * Verifies a UsePotionResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a UsePotionResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns UsePotionResp
         */
        public static fromObject(object: { [k: string]: any }): proto.UsePotionResp;

        /**
         * Creates a plain object from a UsePotionResp message. Also converts values to other types if specified.
         * @param message UsePotionResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.UsePotionResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this UsePotionResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for UsePotionResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillLearnReq. */
    interface ISkillLearnReq {

        /** SkillLearnReq skillId */
        skillId?: (number|null);
    }

    /** Represents a SkillLearnReq. */
    class SkillLearnReq implements ISkillLearnReq {

        /**
         * Constructs a new SkillLearnReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillLearnReq);

        /** SkillLearnReq skillId. */
        public skillId: number;

        /**
         * Creates a new SkillLearnReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillLearnReq instance
         */
        public static create(properties?: proto.ISkillLearnReq): proto.SkillLearnReq;

        /**
         * Encodes the specified SkillLearnReq message. Does not implicitly {@link proto.SkillLearnReq.verify|verify} messages.
         * @param message SkillLearnReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillLearnReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillLearnReq message, length delimited. Does not implicitly {@link proto.SkillLearnReq.verify|verify} messages.
         * @param message SkillLearnReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillLearnReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillLearnReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillLearnReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillLearnReq;

        /**
         * Decodes a SkillLearnReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillLearnReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillLearnReq;

        /**
         * Verifies a SkillLearnReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillLearnReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillLearnReq
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillLearnReq;

        /**
         * Creates a plain object from a SkillLearnReq message. Also converts values to other types if specified.
         * @param message SkillLearnReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillLearnReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillLearnReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillLearnReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillLearnResp. */
    interface ISkillLearnResp {

        /** SkillLearnResp code */
        code?: (proto.ErrorCode|null);

        /** SkillLearnResp skillId */
        skillId?: (number|null);
    }

    /** Represents a SkillLearnResp. */
    class SkillLearnResp implements ISkillLearnResp {

        /**
         * Constructs a new SkillLearnResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillLearnResp);

        /** SkillLearnResp code. */
        public code: proto.ErrorCode;

        /** SkillLearnResp skillId. */
        public skillId: number;

        /**
         * Creates a new SkillLearnResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillLearnResp instance
         */
        public static create(properties?: proto.ISkillLearnResp): proto.SkillLearnResp;

        /**
         * Encodes the specified SkillLearnResp message. Does not implicitly {@link proto.SkillLearnResp.verify|verify} messages.
         * @param message SkillLearnResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillLearnResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillLearnResp message, length delimited. Does not implicitly {@link proto.SkillLearnResp.verify|verify} messages.
         * @param message SkillLearnResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillLearnResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillLearnResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillLearnResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillLearnResp;

        /**
         * Decodes a SkillLearnResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillLearnResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillLearnResp;

        /**
         * Verifies a SkillLearnResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillLearnResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillLearnResp
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillLearnResp;

        /**
         * Creates a plain object from a SkillLearnResp message. Also converts values to other types if specified.
         * @param message SkillLearnResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillLearnResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillLearnResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillLearnResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillEquipReq. */
    interface ISkillEquipReq {

        /** SkillEquipReq skillId */
        skillId?: (number|null);

        /** SkillEquipReq slotIndex */
        slotIndex?: (number|null);
    }

    /** Represents a SkillEquipReq. */
    class SkillEquipReq implements ISkillEquipReq {

        /**
         * Constructs a new SkillEquipReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillEquipReq);

        /** SkillEquipReq skillId. */
        public skillId: number;

        /** SkillEquipReq slotIndex. */
        public slotIndex: number;

        /**
         * Creates a new SkillEquipReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillEquipReq instance
         */
        public static create(properties?: proto.ISkillEquipReq): proto.SkillEquipReq;

        /**
         * Encodes the specified SkillEquipReq message. Does not implicitly {@link proto.SkillEquipReq.verify|verify} messages.
         * @param message SkillEquipReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillEquipReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillEquipReq message, length delimited. Does not implicitly {@link proto.SkillEquipReq.verify|verify} messages.
         * @param message SkillEquipReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillEquipReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillEquipReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillEquipReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillEquipReq;

        /**
         * Decodes a SkillEquipReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillEquipReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillEquipReq;

        /**
         * Verifies a SkillEquipReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillEquipReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillEquipReq
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillEquipReq;

        /**
         * Creates a plain object from a SkillEquipReq message. Also converts values to other types if specified.
         * @param message SkillEquipReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillEquipReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillEquipReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillEquipReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillEquipResp. */
    interface ISkillEquipResp {

        /** SkillEquipResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a SkillEquipResp. */
    class SkillEquipResp implements ISkillEquipResp {

        /**
         * Constructs a new SkillEquipResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillEquipResp);

        /** SkillEquipResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new SkillEquipResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillEquipResp instance
         */
        public static create(properties?: proto.ISkillEquipResp): proto.SkillEquipResp;

        /**
         * Encodes the specified SkillEquipResp message. Does not implicitly {@link proto.SkillEquipResp.verify|verify} messages.
         * @param message SkillEquipResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillEquipResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillEquipResp message, length delimited. Does not implicitly {@link proto.SkillEquipResp.verify|verify} messages.
         * @param message SkillEquipResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillEquipResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillEquipResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillEquipResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillEquipResp;

        /**
         * Decodes a SkillEquipResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillEquipResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillEquipResp;

        /**
         * Verifies a SkillEquipResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillEquipResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillEquipResp
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillEquipResp;

        /**
         * Creates a plain object from a SkillEquipResp message. Also converts values to other types if specified.
         * @param message SkillEquipResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillEquipResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillEquipResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillEquipResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillEquipBatchReq. */
    interface ISkillEquipBatchReq {

        /** SkillEquipBatchReq skillSlots */
        skillSlots?: (number[]|null);
    }

    /** Represents a SkillEquipBatchReq. */
    class SkillEquipBatchReq implements ISkillEquipBatchReq {

        /**
         * Constructs a new SkillEquipBatchReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillEquipBatchReq);

        /** SkillEquipBatchReq skillSlots. */
        public skillSlots: number[];

        /**
         * Creates a new SkillEquipBatchReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillEquipBatchReq instance
         */
        public static create(properties?: proto.ISkillEquipBatchReq): proto.SkillEquipBatchReq;

        /**
         * Encodes the specified SkillEquipBatchReq message. Does not implicitly {@link proto.SkillEquipBatchReq.verify|verify} messages.
         * @param message SkillEquipBatchReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillEquipBatchReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillEquipBatchReq message, length delimited. Does not implicitly {@link proto.SkillEquipBatchReq.verify|verify} messages.
         * @param message SkillEquipBatchReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillEquipBatchReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillEquipBatchReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillEquipBatchReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillEquipBatchReq;

        /**
         * Decodes a SkillEquipBatchReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillEquipBatchReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillEquipBatchReq;

        /**
         * Verifies a SkillEquipBatchReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillEquipBatchReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillEquipBatchReq
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillEquipBatchReq;

        /**
         * Creates a plain object from a SkillEquipBatchReq message. Also converts values to other types if specified.
         * @param message SkillEquipBatchReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillEquipBatchReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillEquipBatchReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillEquipBatchReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillEquipBatchResp. */
    interface ISkillEquipBatchResp {

        /** SkillEquipBatchResp code */
        code?: (proto.ErrorCode|null);

        /** SkillEquipBatchResp skillSlots */
        skillSlots?: (number[]|null);
    }

    /** Represents a SkillEquipBatchResp. */
    class SkillEquipBatchResp implements ISkillEquipBatchResp {

        /**
         * Constructs a new SkillEquipBatchResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillEquipBatchResp);

        /** SkillEquipBatchResp code. */
        public code: proto.ErrorCode;

        /** SkillEquipBatchResp skillSlots. */
        public skillSlots: number[];

        /**
         * Creates a new SkillEquipBatchResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillEquipBatchResp instance
         */
        public static create(properties?: proto.ISkillEquipBatchResp): proto.SkillEquipBatchResp;

        /**
         * Encodes the specified SkillEquipBatchResp message. Does not implicitly {@link proto.SkillEquipBatchResp.verify|verify} messages.
         * @param message SkillEquipBatchResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillEquipBatchResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillEquipBatchResp message, length delimited. Does not implicitly {@link proto.SkillEquipBatchResp.verify|verify} messages.
         * @param message SkillEquipBatchResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillEquipBatchResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillEquipBatchResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillEquipBatchResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillEquipBatchResp;

        /**
         * Decodes a SkillEquipBatchResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillEquipBatchResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillEquipBatchResp;

        /**
         * Verifies a SkillEquipBatchResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillEquipBatchResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillEquipBatchResp
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillEquipBatchResp;

        /**
         * Creates a plain object from a SkillEquipBatchResp message. Also converts values to other types if specified.
         * @param message SkillEquipBatchResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillEquipBatchResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillEquipBatchResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillEquipBatchResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillTogglePassiveReq. */
    interface ISkillTogglePassiveReq {

        /** SkillTogglePassiveReq skillId */
        skillId?: (number|null);

        /** SkillTogglePassiveReq enable */
        enable?: (boolean|null);
    }

    /** Represents a SkillTogglePassiveReq. */
    class SkillTogglePassiveReq implements ISkillTogglePassiveReq {

        /**
         * Constructs a new SkillTogglePassiveReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillTogglePassiveReq);

        /** SkillTogglePassiveReq skillId. */
        public skillId: number;

        /** SkillTogglePassiveReq enable. */
        public enable: boolean;

        /**
         * Creates a new SkillTogglePassiveReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillTogglePassiveReq instance
         */
        public static create(properties?: proto.ISkillTogglePassiveReq): proto.SkillTogglePassiveReq;

        /**
         * Encodes the specified SkillTogglePassiveReq message. Does not implicitly {@link proto.SkillTogglePassiveReq.verify|verify} messages.
         * @param message SkillTogglePassiveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillTogglePassiveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillTogglePassiveReq message, length delimited. Does not implicitly {@link proto.SkillTogglePassiveReq.verify|verify} messages.
         * @param message SkillTogglePassiveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillTogglePassiveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillTogglePassiveReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillTogglePassiveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillTogglePassiveReq;

        /**
         * Decodes a SkillTogglePassiveReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillTogglePassiveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillTogglePassiveReq;

        /**
         * Verifies a SkillTogglePassiveReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillTogglePassiveReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillTogglePassiveReq
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillTogglePassiveReq;

        /**
         * Creates a plain object from a SkillTogglePassiveReq message. Also converts values to other types if specified.
         * @param message SkillTogglePassiveReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillTogglePassiveReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillTogglePassiveReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillTogglePassiveReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SkillTogglePassiveResp. */
    interface ISkillTogglePassiveResp {

        /** SkillTogglePassiveResp code */
        code?: (proto.ErrorCode|null);

        /** SkillTogglePassiveResp skillId */
        skillId?: (number|null);

        /** SkillTogglePassiveResp enable */
        enable?: (boolean|null);
    }

    /** Represents a SkillTogglePassiveResp. */
    class SkillTogglePassiveResp implements ISkillTogglePassiveResp {

        /**
         * Constructs a new SkillTogglePassiveResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISkillTogglePassiveResp);

        /** SkillTogglePassiveResp code. */
        public code: proto.ErrorCode;

        /** SkillTogglePassiveResp skillId. */
        public skillId: number;

        /** SkillTogglePassiveResp enable. */
        public enable: boolean;

        /**
         * Creates a new SkillTogglePassiveResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SkillTogglePassiveResp instance
         */
        public static create(properties?: proto.ISkillTogglePassiveResp): proto.SkillTogglePassiveResp;

        /**
         * Encodes the specified SkillTogglePassiveResp message. Does not implicitly {@link proto.SkillTogglePassiveResp.verify|verify} messages.
         * @param message SkillTogglePassiveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISkillTogglePassiveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SkillTogglePassiveResp message, length delimited. Does not implicitly {@link proto.SkillTogglePassiveResp.verify|verify} messages.
         * @param message SkillTogglePassiveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISkillTogglePassiveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SkillTogglePassiveResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SkillTogglePassiveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SkillTogglePassiveResp;

        /**
         * Decodes a SkillTogglePassiveResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SkillTogglePassiveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SkillTogglePassiveResp;

        /**
         * Verifies a SkillTogglePassiveResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SkillTogglePassiveResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SkillTogglePassiveResp
         */
        public static fromObject(object: { [k: string]: any }): proto.SkillTogglePassiveResp;

        /**
         * Creates a plain object from a SkillTogglePassiveResp message. Also converts values to other types if specified.
         * @param message SkillTogglePassiveResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SkillTogglePassiveResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SkillTogglePassiveResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SkillTogglePassiveResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ShopBuyReq. */
    interface IShopBuyReq {

        /** ShopBuyReq shopItemId */
        shopItemId?: (number|null);

        /** ShopBuyReq count */
        count?: (number|null);
    }

    /** Represents a ShopBuyReq. */
    class ShopBuyReq implements IShopBuyReq {

        /**
         * Constructs a new ShopBuyReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IShopBuyReq);

        /** ShopBuyReq shopItemId. */
        public shopItemId: number;

        /** ShopBuyReq count. */
        public count: number;

        /**
         * Creates a new ShopBuyReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ShopBuyReq instance
         */
        public static create(properties?: proto.IShopBuyReq): proto.ShopBuyReq;

        /**
         * Encodes the specified ShopBuyReq message. Does not implicitly {@link proto.ShopBuyReq.verify|verify} messages.
         * @param message ShopBuyReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IShopBuyReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ShopBuyReq message, length delimited. Does not implicitly {@link proto.ShopBuyReq.verify|verify} messages.
         * @param message ShopBuyReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IShopBuyReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ShopBuyReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ShopBuyReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ShopBuyReq;

        /**
         * Decodes a ShopBuyReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ShopBuyReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ShopBuyReq;

        /**
         * Verifies a ShopBuyReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ShopBuyReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ShopBuyReq
         */
        public static fromObject(object: { [k: string]: any }): proto.ShopBuyReq;

        /**
         * Creates a plain object from a ShopBuyReq message. Also converts values to other types if specified.
         * @param message ShopBuyReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ShopBuyReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ShopBuyReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ShopBuyReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ShopBuyResp. */
    interface IShopBuyResp {

        /** ShopBuyResp code */
        code?: (proto.ErrorCode|null);

        /** ShopBuyResp goldLeft */
        goldLeft?: (number|Long|null);
    }

    /** Represents a ShopBuyResp. */
    class ShopBuyResp implements IShopBuyResp {

        /**
         * Constructs a new ShopBuyResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IShopBuyResp);

        /** ShopBuyResp code. */
        public code: proto.ErrorCode;

        /** ShopBuyResp goldLeft. */
        public goldLeft: (number|Long);

        /**
         * Creates a new ShopBuyResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ShopBuyResp instance
         */
        public static create(properties?: proto.IShopBuyResp): proto.ShopBuyResp;

        /**
         * Encodes the specified ShopBuyResp message. Does not implicitly {@link proto.ShopBuyResp.verify|verify} messages.
         * @param message ShopBuyResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IShopBuyResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ShopBuyResp message, length delimited. Does not implicitly {@link proto.ShopBuyResp.verify|verify} messages.
         * @param message ShopBuyResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IShopBuyResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ShopBuyResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ShopBuyResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ShopBuyResp;

        /**
         * Decodes a ShopBuyResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ShopBuyResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ShopBuyResp;

        /**
         * Verifies a ShopBuyResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ShopBuyResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ShopBuyResp
         */
        public static fromObject(object: { [k: string]: any }): proto.ShopBuyResp;

        /**
         * Creates a plain object from a ShopBuyResp message. Also converts values to other types if specified.
         * @param message ShopBuyResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ShopBuyResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ShopBuyResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ShopBuyResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a GmCommandReq. */
    interface IGmCommandReq {

        /** GmCommandReq command */
        command?: (string|null);
    }

    /** Represents a GmCommandReq. */
    class GmCommandReq implements IGmCommandReq {

        /**
         * Constructs a new GmCommandReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IGmCommandReq);

        /** GmCommandReq command. */
        public command: string;

        /**
         * Creates a new GmCommandReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns GmCommandReq instance
         */
        public static create(properties?: proto.IGmCommandReq): proto.GmCommandReq;

        /**
         * Encodes the specified GmCommandReq message. Does not implicitly {@link proto.GmCommandReq.verify|verify} messages.
         * @param message GmCommandReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IGmCommandReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified GmCommandReq message, length delimited. Does not implicitly {@link proto.GmCommandReq.verify|verify} messages.
         * @param message GmCommandReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IGmCommandReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a GmCommandReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns GmCommandReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.GmCommandReq;

        /**
         * Decodes a GmCommandReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns GmCommandReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.GmCommandReq;

        /**
         * Verifies a GmCommandReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a GmCommandReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns GmCommandReq
         */
        public static fromObject(object: { [k: string]: any }): proto.GmCommandReq;

        /**
         * Creates a plain object from a GmCommandReq message. Also converts values to other types if specified.
         * @param message GmCommandReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.GmCommandReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this GmCommandReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for GmCommandReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a GmCommandResp. */
    interface IGmCommandResp {

        /** GmCommandResp code */
        code?: (proto.ErrorCode|null);

        /** GmCommandResp output */
        output?: (string|null);

        /** GmCommandResp help */
        help?: (string|null);
    }

    /** Represents a GmCommandResp. */
    class GmCommandResp implements IGmCommandResp {

        /**
         * Constructs a new GmCommandResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IGmCommandResp);

        /** GmCommandResp code. */
        public code: proto.ErrorCode;

        /** GmCommandResp output. */
        public output: string;

        /** GmCommandResp help. */
        public help: string;

        /**
         * Creates a new GmCommandResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns GmCommandResp instance
         */
        public static create(properties?: proto.IGmCommandResp): proto.GmCommandResp;

        /**
         * Encodes the specified GmCommandResp message. Does not implicitly {@link proto.GmCommandResp.verify|verify} messages.
         * @param message GmCommandResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IGmCommandResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified GmCommandResp message, length delimited. Does not implicitly {@link proto.GmCommandResp.verify|verify} messages.
         * @param message GmCommandResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IGmCommandResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a GmCommandResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns GmCommandResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.GmCommandResp;

        /**
         * Decodes a GmCommandResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns GmCommandResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.GmCommandResp;

        /**
         * Verifies a GmCommandResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a GmCommandResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns GmCommandResp
         */
        public static fromObject(object: { [k: string]: any }): proto.GmCommandResp;

        /**
         * Creates a plain object from a GmCommandResp message. Also converts values to other types if specified.
         * @param message GmCommandResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.GmCommandResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this GmCommandResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for GmCommandResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a GmListReq. */
    interface IGmListReq {
    }

    /** Represents a GmListReq. */
    class GmListReq implements IGmListReq {

        /**
         * Constructs a new GmListReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IGmListReq);

        /**
         * Creates a new GmListReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns GmListReq instance
         */
        public static create(properties?: proto.IGmListReq): proto.GmListReq;

        /**
         * Encodes the specified GmListReq message. Does not implicitly {@link proto.GmListReq.verify|verify} messages.
         * @param message GmListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IGmListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified GmListReq message, length delimited. Does not implicitly {@link proto.GmListReq.verify|verify} messages.
         * @param message GmListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IGmListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a GmListReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns GmListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.GmListReq;

        /**
         * Decodes a GmListReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns GmListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.GmListReq;

        /**
         * Verifies a GmListReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a GmListReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns GmListReq
         */
        public static fromObject(object: { [k: string]: any }): proto.GmListReq;

        /**
         * Creates a plain object from a GmListReq message. Also converts values to other types if specified.
         * @param message GmListReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.GmListReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this GmListReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for GmListReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a GmListResp. */
    interface IGmListResp {

        /** GmListResp code */
        code?: (proto.ErrorCode|null);

        /** GmListResp commands */
        commands?: (proto.IGmCommandInfo[]|null);
    }

    /** Represents a GmListResp. */
    class GmListResp implements IGmListResp {

        /**
         * Constructs a new GmListResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IGmListResp);

        /** GmListResp code. */
        public code: proto.ErrorCode;

        /** GmListResp commands. */
        public commands: proto.IGmCommandInfo[];

        /**
         * Creates a new GmListResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns GmListResp instance
         */
        public static create(properties?: proto.IGmListResp): proto.GmListResp;

        /**
         * Encodes the specified GmListResp message. Does not implicitly {@link proto.GmListResp.verify|verify} messages.
         * @param message GmListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IGmListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified GmListResp message, length delimited. Does not implicitly {@link proto.GmListResp.verify|verify} messages.
         * @param message GmListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IGmListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a GmListResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns GmListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.GmListResp;

        /**
         * Decodes a GmListResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns GmListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.GmListResp;

        /**
         * Verifies a GmListResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a GmListResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns GmListResp
         */
        public static fromObject(object: { [k: string]: any }): proto.GmListResp;

        /**
         * Creates a plain object from a GmListResp message. Also converts values to other types if specified.
         * @param message GmListResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.GmListResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this GmListResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for GmListResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a GmCommandInfo. */
    interface IGmCommandInfo {

        /** GmCommandInfo category */
        category?: (string|null);

        /** GmCommandInfo name */
        name?: (string|null);

        /** GmCommandInfo alias */
        alias?: (string|null);

        /** GmCommandInfo help */
        help?: (string|null);

        /** GmCommandInfo paramHint */
        paramHint?: (string|null);
    }

    /** Represents a GmCommandInfo. */
    class GmCommandInfo implements IGmCommandInfo {

        /**
         * Constructs a new GmCommandInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IGmCommandInfo);

        /** GmCommandInfo category. */
        public category: string;

        /** GmCommandInfo name. */
        public name: string;

        /** GmCommandInfo alias. */
        public alias: string;

        /** GmCommandInfo help. */
        public help: string;

        /** GmCommandInfo paramHint. */
        public paramHint: string;

        /**
         * Creates a new GmCommandInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns GmCommandInfo instance
         */
        public static create(properties?: proto.IGmCommandInfo): proto.GmCommandInfo;

        /**
         * Encodes the specified GmCommandInfo message. Does not implicitly {@link proto.GmCommandInfo.verify|verify} messages.
         * @param message GmCommandInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IGmCommandInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified GmCommandInfo message, length delimited. Does not implicitly {@link proto.GmCommandInfo.verify|verify} messages.
         * @param message GmCommandInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IGmCommandInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a GmCommandInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns GmCommandInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.GmCommandInfo;

        /**
         * Decodes a GmCommandInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns GmCommandInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.GmCommandInfo;

        /**
         * Verifies a GmCommandInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a GmCommandInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns GmCommandInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.GmCommandInfo;

        /**
         * Creates a plain object from a GmCommandInfo message. Also converts values to other types if specified.
         * @param message GmCommandInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.GmCommandInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this GmCommandInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for GmCommandInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a QuestClaimReq. */
    interface IQuestClaimReq {

        /** QuestClaimReq questId */
        questId?: (number|null);
    }

    /** Represents a QuestClaimReq. */
    class QuestClaimReq implements IQuestClaimReq {

        /**
         * Constructs a new QuestClaimReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IQuestClaimReq);

        /** QuestClaimReq questId. */
        public questId: number;

        /**
         * Creates a new QuestClaimReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns QuestClaimReq instance
         */
        public static create(properties?: proto.IQuestClaimReq): proto.QuestClaimReq;

        /**
         * Encodes the specified QuestClaimReq message. Does not implicitly {@link proto.QuestClaimReq.verify|verify} messages.
         * @param message QuestClaimReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IQuestClaimReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified QuestClaimReq message, length delimited. Does not implicitly {@link proto.QuestClaimReq.verify|verify} messages.
         * @param message QuestClaimReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IQuestClaimReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a QuestClaimReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns QuestClaimReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.QuestClaimReq;

        /**
         * Decodes a QuestClaimReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns QuestClaimReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.QuestClaimReq;

        /**
         * Verifies a QuestClaimReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a QuestClaimReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns QuestClaimReq
         */
        public static fromObject(object: { [k: string]: any }): proto.QuestClaimReq;

        /**
         * Creates a plain object from a QuestClaimReq message. Also converts values to other types if specified.
         * @param message QuestClaimReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.QuestClaimReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this QuestClaimReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for QuestClaimReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a QuestClaimResp. */
    interface IQuestClaimResp {

        /** QuestClaimResp code */
        code?: (proto.ErrorCode|null);

        /** QuestClaimResp questId */
        questId?: (number|null);
    }

    /** Represents a QuestClaimResp. */
    class QuestClaimResp implements IQuestClaimResp {

        /**
         * Constructs a new QuestClaimResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IQuestClaimResp);

        /** QuestClaimResp code. */
        public code: proto.ErrorCode;

        /** QuestClaimResp questId. */
        public questId: number;

        /**
         * Creates a new QuestClaimResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns QuestClaimResp instance
         */
        public static create(properties?: proto.IQuestClaimResp): proto.QuestClaimResp;

        /**
         * Encodes the specified QuestClaimResp message. Does not implicitly {@link proto.QuestClaimResp.verify|verify} messages.
         * @param message QuestClaimResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IQuestClaimResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified QuestClaimResp message, length delimited. Does not implicitly {@link proto.QuestClaimResp.verify|verify} messages.
         * @param message QuestClaimResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IQuestClaimResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a QuestClaimResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns QuestClaimResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.QuestClaimResp;

        /**
         * Decodes a QuestClaimResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns QuestClaimResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.QuestClaimResp;

        /**
         * Verifies a QuestClaimResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a QuestClaimResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns QuestClaimResp
         */
        public static fromObject(object: { [k: string]: any }): proto.QuestClaimResp;

        /**
         * Creates a plain object from a QuestClaimResp message. Also converts values to other types if specified.
         * @param message QuestClaimResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.QuestClaimResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this QuestClaimResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for QuestClaimResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailListReq. */
    interface IMailListReq {
    }

    /** Represents a MailListReq. */
    class MailListReq implements IMailListReq {

        /**
         * Constructs a new MailListReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailListReq);

        /**
         * Creates a new MailListReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailListReq instance
         */
        public static create(properties?: proto.IMailListReq): proto.MailListReq;

        /**
         * Encodes the specified MailListReq message. Does not implicitly {@link proto.MailListReq.verify|verify} messages.
         * @param message MailListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailListReq message, length delimited. Does not implicitly {@link proto.MailListReq.verify|verify} messages.
         * @param message MailListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailListReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailListReq;

        /**
         * Decodes a MailListReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailListReq;

        /**
         * Verifies a MailListReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailListReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailListReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MailListReq;

        /**
         * Creates a plain object from a MailListReq message. Also converts values to other types if specified.
         * @param message MailListReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailListReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailListReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailListReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailListResp. */
    interface IMailListResp {

        /** MailListResp code */
        code?: (proto.ErrorCode|null);

        /** MailListResp mails */
        mails?: (proto.IMailInfo[]|null);
    }

    /** Represents a MailListResp. */
    class MailListResp implements IMailListResp {

        /**
         * Constructs a new MailListResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailListResp);

        /** MailListResp code. */
        public code: proto.ErrorCode;

        /** MailListResp mails. */
        public mails: proto.IMailInfo[];

        /**
         * Creates a new MailListResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailListResp instance
         */
        public static create(properties?: proto.IMailListResp): proto.MailListResp;

        /**
         * Encodes the specified MailListResp message. Does not implicitly {@link proto.MailListResp.verify|verify} messages.
         * @param message MailListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailListResp message, length delimited. Does not implicitly {@link proto.MailListResp.verify|verify} messages.
         * @param message MailListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailListResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailListResp;

        /**
         * Decodes a MailListResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailListResp;

        /**
         * Verifies a MailListResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailListResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailListResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MailListResp;

        /**
         * Creates a plain object from a MailListResp message. Also converts values to other types if specified.
         * @param message MailListResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailListResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailListResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailListResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailClaimReq. */
    interface IMailClaimReq {

        /** MailClaimReq mailId */
        mailId?: (number|Long|null);

        /** MailClaimReq claimAll */
        claimAll?: (boolean|null);
    }

    /** Represents a MailClaimReq. */
    class MailClaimReq implements IMailClaimReq {

        /**
         * Constructs a new MailClaimReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailClaimReq);

        /** MailClaimReq mailId. */
        public mailId: (number|Long);

        /** MailClaimReq claimAll. */
        public claimAll: boolean;

        /**
         * Creates a new MailClaimReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailClaimReq instance
         */
        public static create(properties?: proto.IMailClaimReq): proto.MailClaimReq;

        /**
         * Encodes the specified MailClaimReq message. Does not implicitly {@link proto.MailClaimReq.verify|verify} messages.
         * @param message MailClaimReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailClaimReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailClaimReq message, length delimited. Does not implicitly {@link proto.MailClaimReq.verify|verify} messages.
         * @param message MailClaimReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailClaimReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailClaimReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailClaimReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailClaimReq;

        /**
         * Decodes a MailClaimReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailClaimReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailClaimReq;

        /**
         * Verifies a MailClaimReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailClaimReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailClaimReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MailClaimReq;

        /**
         * Creates a plain object from a MailClaimReq message. Also converts values to other types if specified.
         * @param message MailClaimReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailClaimReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailClaimReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailClaimReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailClaimResp. */
    interface IMailClaimResp {

        /** MailClaimResp code */
        code?: (proto.ErrorCode|null);

        /** MailClaimResp claimedIds */
        claimedIds?: ((number|Long)[]|null);
    }

    /** Represents a MailClaimResp. */
    class MailClaimResp implements IMailClaimResp {

        /**
         * Constructs a new MailClaimResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailClaimResp);

        /** MailClaimResp code. */
        public code: proto.ErrorCode;

        /** MailClaimResp claimedIds. */
        public claimedIds: (number|Long)[];

        /**
         * Creates a new MailClaimResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailClaimResp instance
         */
        public static create(properties?: proto.IMailClaimResp): proto.MailClaimResp;

        /**
         * Encodes the specified MailClaimResp message. Does not implicitly {@link proto.MailClaimResp.verify|verify} messages.
         * @param message MailClaimResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailClaimResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailClaimResp message, length delimited. Does not implicitly {@link proto.MailClaimResp.verify|verify} messages.
         * @param message MailClaimResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailClaimResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailClaimResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailClaimResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailClaimResp;

        /**
         * Decodes a MailClaimResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailClaimResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailClaimResp;

        /**
         * Verifies a MailClaimResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailClaimResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailClaimResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MailClaimResp;

        /**
         * Creates a plain object from a MailClaimResp message. Also converts values to other types if specified.
         * @param message MailClaimResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailClaimResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailClaimResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailClaimResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailDeleteReq. */
    interface IMailDeleteReq {

        /** MailDeleteReq mailId */
        mailId?: (number|Long|null);
    }

    /** Represents a MailDeleteReq. */
    class MailDeleteReq implements IMailDeleteReq {

        /**
         * Constructs a new MailDeleteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailDeleteReq);

        /** MailDeleteReq mailId. */
        public mailId: (number|Long);

        /**
         * Creates a new MailDeleteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailDeleteReq instance
         */
        public static create(properties?: proto.IMailDeleteReq): proto.MailDeleteReq;

        /**
         * Encodes the specified MailDeleteReq message. Does not implicitly {@link proto.MailDeleteReq.verify|verify} messages.
         * @param message MailDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailDeleteReq message, length delimited. Does not implicitly {@link proto.MailDeleteReq.verify|verify} messages.
         * @param message MailDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailDeleteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailDeleteReq;

        /**
         * Decodes a MailDeleteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailDeleteReq;

        /**
         * Verifies a MailDeleteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailDeleteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailDeleteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MailDeleteReq;

        /**
         * Creates a plain object from a MailDeleteReq message. Also converts values to other types if specified.
         * @param message MailDeleteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailDeleteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailDeleteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailDeleteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailDeleteResp. */
    interface IMailDeleteResp {

        /** MailDeleteResp code */
        code?: (proto.ErrorCode|null);

        /** MailDeleteResp mailId */
        mailId?: (number|Long|null);
    }

    /** Represents a MailDeleteResp. */
    class MailDeleteResp implements IMailDeleteResp {

        /**
         * Constructs a new MailDeleteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailDeleteResp);

        /** MailDeleteResp code. */
        public code: proto.ErrorCode;

        /** MailDeleteResp mailId. */
        public mailId: (number|Long);

        /**
         * Creates a new MailDeleteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailDeleteResp instance
         */
        public static create(properties?: proto.IMailDeleteResp): proto.MailDeleteResp;

        /**
         * Encodes the specified MailDeleteResp message. Does not implicitly {@link proto.MailDeleteResp.verify|verify} messages.
         * @param message MailDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailDeleteResp message, length delimited. Does not implicitly {@link proto.MailDeleteResp.verify|verify} messages.
         * @param message MailDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailDeleteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailDeleteResp;

        /**
         * Decodes a MailDeleteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailDeleteResp;

        /**
         * Verifies a MailDeleteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailDeleteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailDeleteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MailDeleteResp;

        /**
         * Creates a plain object from a MailDeleteResp message. Also converts values to other types if specified.
         * @param message MailDeleteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailDeleteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailDeleteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailDeleteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SignInClaimReq. */
    interface ISignInClaimReq {
    }

    /** Represents a SignInClaimReq. */
    class SignInClaimReq implements ISignInClaimReq {

        /**
         * Constructs a new SignInClaimReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISignInClaimReq);

        /**
         * Creates a new SignInClaimReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SignInClaimReq instance
         */
        public static create(properties?: proto.ISignInClaimReq): proto.SignInClaimReq;

        /**
         * Encodes the specified SignInClaimReq message. Does not implicitly {@link proto.SignInClaimReq.verify|verify} messages.
         * @param message SignInClaimReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISignInClaimReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SignInClaimReq message, length delimited. Does not implicitly {@link proto.SignInClaimReq.verify|verify} messages.
         * @param message SignInClaimReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISignInClaimReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SignInClaimReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SignInClaimReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SignInClaimReq;

        /**
         * Decodes a SignInClaimReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SignInClaimReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SignInClaimReq;

        /**
         * Verifies a SignInClaimReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SignInClaimReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SignInClaimReq
         */
        public static fromObject(object: { [k: string]: any }): proto.SignInClaimReq;

        /**
         * Creates a plain object from a SignInClaimReq message. Also converts values to other types if specified.
         * @param message SignInClaimReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SignInClaimReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SignInClaimReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SignInClaimReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a SignInClaimResp. */
    interface ISignInClaimResp {

        /** SignInClaimResp code */
        code?: (proto.ErrorCode|null);

        /** SignInClaimResp rewardDay */
        rewardDay?: (number|null);

        /** SignInClaimResp signIn */
        signIn?: (proto.ISignInStatus|null);
    }

    /** Represents a SignInClaimResp. */
    class SignInClaimResp implements ISignInClaimResp {

        /**
         * Constructs a new SignInClaimResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ISignInClaimResp);

        /** SignInClaimResp code. */
        public code: proto.ErrorCode;

        /** SignInClaimResp rewardDay. */
        public rewardDay: number;

        /** SignInClaimResp signIn. */
        public signIn?: (proto.ISignInStatus|null);

        /**
         * Creates a new SignInClaimResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns SignInClaimResp instance
         */
        public static create(properties?: proto.ISignInClaimResp): proto.SignInClaimResp;

        /**
         * Encodes the specified SignInClaimResp message. Does not implicitly {@link proto.SignInClaimResp.verify|verify} messages.
         * @param message SignInClaimResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ISignInClaimResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified SignInClaimResp message, length delimited. Does not implicitly {@link proto.SignInClaimResp.verify|verify} messages.
         * @param message SignInClaimResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ISignInClaimResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a SignInClaimResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns SignInClaimResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.SignInClaimResp;

        /**
         * Decodes a SignInClaimResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns SignInClaimResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.SignInClaimResp;

        /**
         * Verifies a SignInClaimResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a SignInClaimResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns SignInClaimResp
         */
        public static fromObject(object: { [k: string]: any }): proto.SignInClaimResp;

        /**
         * Creates a plain object from a SignInClaimResp message. Also converts values to other types if specified.
         * @param message SignInClaimResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.SignInClaimResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this SignInClaimResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for SignInClaimResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TitleEquipReq. */
    interface ITitleEquipReq {

        /** TitleEquipReq titleId */
        titleId?: (number|null);
    }

    /** Represents a TitleEquipReq. */
    class TitleEquipReq implements ITitleEquipReq {

        /**
         * Constructs a new TitleEquipReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITitleEquipReq);

        /** TitleEquipReq titleId. */
        public titleId: number;

        /**
         * Creates a new TitleEquipReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TitleEquipReq instance
         */
        public static create(properties?: proto.ITitleEquipReq): proto.TitleEquipReq;

        /**
         * Encodes the specified TitleEquipReq message. Does not implicitly {@link proto.TitleEquipReq.verify|verify} messages.
         * @param message TitleEquipReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITitleEquipReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TitleEquipReq message, length delimited. Does not implicitly {@link proto.TitleEquipReq.verify|verify} messages.
         * @param message TitleEquipReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITitleEquipReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TitleEquipReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TitleEquipReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TitleEquipReq;

        /**
         * Decodes a TitleEquipReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TitleEquipReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TitleEquipReq;

        /**
         * Verifies a TitleEquipReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TitleEquipReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TitleEquipReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TitleEquipReq;

        /**
         * Creates a plain object from a TitleEquipReq message. Also converts values to other types if specified.
         * @param message TitleEquipReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TitleEquipReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TitleEquipReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TitleEquipReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TitleEquipResp. */
    interface ITitleEquipResp {

        /** TitleEquipResp code */
        code?: (proto.ErrorCode|null);

        /** TitleEquipResp titleId */
        titleId?: (number|null);
    }

    /** Represents a TitleEquipResp. */
    class TitleEquipResp implements ITitleEquipResp {

        /**
         * Constructs a new TitleEquipResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITitleEquipResp);

        /** TitleEquipResp code. */
        public code: proto.ErrorCode;

        /** TitleEquipResp titleId. */
        public titleId: number;

        /**
         * Creates a new TitleEquipResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TitleEquipResp instance
         */
        public static create(properties?: proto.ITitleEquipResp): proto.TitleEquipResp;

        /**
         * Encodes the specified TitleEquipResp message. Does not implicitly {@link proto.TitleEquipResp.verify|verify} messages.
         * @param message TitleEquipResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITitleEquipResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TitleEquipResp message, length delimited. Does not implicitly {@link proto.TitleEquipResp.verify|verify} messages.
         * @param message TitleEquipResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITitleEquipResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TitleEquipResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TitleEquipResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TitleEquipResp;

        /**
         * Decodes a TitleEquipResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TitleEquipResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TitleEquipResp;

        /**
         * Verifies a TitleEquipResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TitleEquipResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TitleEquipResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TitleEquipResp;

        /**
         * Creates a plain object from a TitleEquipResp message. Also converts values to other types if specified.
         * @param message TitleEquipResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TitleEquipResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TitleEquipResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TitleEquipResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a QuestUpdatePush. */
    interface IQuestUpdatePush {

        /** QuestUpdatePush quests */
        quests?: (proto.IQuestProgress[]|null);
    }

    /** Represents a QuestUpdatePush. */
    class QuestUpdatePush implements IQuestUpdatePush {

        /**
         * Constructs a new QuestUpdatePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IQuestUpdatePush);

        /** QuestUpdatePush quests. */
        public quests: proto.IQuestProgress[];

        /**
         * Creates a new QuestUpdatePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns QuestUpdatePush instance
         */
        public static create(properties?: proto.IQuestUpdatePush): proto.QuestUpdatePush;

        /**
         * Encodes the specified QuestUpdatePush message. Does not implicitly {@link proto.QuestUpdatePush.verify|verify} messages.
         * @param message QuestUpdatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IQuestUpdatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified QuestUpdatePush message, length delimited. Does not implicitly {@link proto.QuestUpdatePush.verify|verify} messages.
         * @param message QuestUpdatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IQuestUpdatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a QuestUpdatePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns QuestUpdatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.QuestUpdatePush;

        /**
         * Decodes a QuestUpdatePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns QuestUpdatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.QuestUpdatePush;

        /**
         * Verifies a QuestUpdatePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a QuestUpdatePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns QuestUpdatePush
         */
        public static fromObject(object: { [k: string]: any }): proto.QuestUpdatePush;

        /**
         * Creates a plain object from a QuestUpdatePush message. Also converts values to other types if specified.
         * @param message QuestUpdatePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.QuestUpdatePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this QuestUpdatePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for QuestUpdatePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MailNewPush. */
    interface IMailNewPush {

        /** MailNewPush mail */
        mail?: (proto.IMailInfo|null);
    }

    /** Represents a MailNewPush. */
    class MailNewPush implements IMailNewPush {

        /**
         * Constructs a new MailNewPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMailNewPush);

        /** MailNewPush mail. */
        public mail?: (proto.IMailInfo|null);

        /**
         * Creates a new MailNewPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MailNewPush instance
         */
        public static create(properties?: proto.IMailNewPush): proto.MailNewPush;

        /**
         * Encodes the specified MailNewPush message. Does not implicitly {@link proto.MailNewPush.verify|verify} messages.
         * @param message MailNewPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMailNewPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MailNewPush message, length delimited. Does not implicitly {@link proto.MailNewPush.verify|verify} messages.
         * @param message MailNewPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMailNewPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MailNewPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MailNewPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MailNewPush;

        /**
         * Decodes a MailNewPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MailNewPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MailNewPush;

        /**
         * Verifies a MailNewPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MailNewPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MailNewPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MailNewPush;

        /**
         * Creates a plain object from a MailNewPush message. Also converts values to other types if specified.
         * @param message MailNewPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MailNewPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MailNewPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MailNewPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamListReq. */
    interface ITeamListReq {

        /** TeamListReq goalMapId */
        goalMapId?: (number|null);
    }

    /** Represents a TeamListReq. */
    class TeamListReq implements ITeamListReq {

        /**
         * Constructs a new TeamListReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamListReq);

        /** TeamListReq goalMapId. */
        public goalMapId: number;

        /**
         * Creates a new TeamListReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamListReq instance
         */
        public static create(properties?: proto.ITeamListReq): proto.TeamListReq;

        /**
         * Encodes the specified TeamListReq message. Does not implicitly {@link proto.TeamListReq.verify|verify} messages.
         * @param message TeamListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamListReq message, length delimited. Does not implicitly {@link proto.TeamListReq.verify|verify} messages.
         * @param message TeamListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamListReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamListReq;

        /**
         * Decodes a TeamListReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamListReq;

        /**
         * Verifies a TeamListReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamListReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamListReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamListReq;

        /**
         * Creates a plain object from a TeamListReq message. Also converts values to other types if specified.
         * @param message TeamListReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamListReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamListReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamListReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamListResp. */
    interface ITeamListResp {

        /** TeamListResp code */
        code?: (proto.ErrorCode|null);

        /** TeamListResp teams */
        teams?: (proto.ITeamInfo[]|null);
    }

    /** Represents a TeamListResp. */
    class TeamListResp implements ITeamListResp {

        /**
         * Constructs a new TeamListResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamListResp);

        /** TeamListResp code. */
        public code: proto.ErrorCode;

        /** TeamListResp teams. */
        public teams: proto.ITeamInfo[];

        /**
         * Creates a new TeamListResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamListResp instance
         */
        public static create(properties?: proto.ITeamListResp): proto.TeamListResp;

        /**
         * Encodes the specified TeamListResp message. Does not implicitly {@link proto.TeamListResp.verify|verify} messages.
         * @param message TeamListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamListResp message, length delimited. Does not implicitly {@link proto.TeamListResp.verify|verify} messages.
         * @param message TeamListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamListResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamListResp;

        /**
         * Decodes a TeamListResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamListResp;

        /**
         * Verifies a TeamListResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamListResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamListResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamListResp;

        /**
         * Creates a plain object from a TeamListResp message. Also converts values to other types if specified.
         * @param message TeamListResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamListResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamListResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamListResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamCreateReq. */
    interface ITeamCreateReq {

        /** TeamCreateReq teamName */
        teamName?: (string|null);

        /** TeamCreateReq goalMapId */
        goalMapId?: (number|null);
    }

    /** Represents a TeamCreateReq. */
    class TeamCreateReq implements ITeamCreateReq {

        /**
         * Constructs a new TeamCreateReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamCreateReq);

        /** TeamCreateReq teamName. */
        public teamName: string;

        /** TeamCreateReq goalMapId. */
        public goalMapId: number;

        /**
         * Creates a new TeamCreateReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamCreateReq instance
         */
        public static create(properties?: proto.ITeamCreateReq): proto.TeamCreateReq;

        /**
         * Encodes the specified TeamCreateReq message. Does not implicitly {@link proto.TeamCreateReq.verify|verify} messages.
         * @param message TeamCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamCreateReq message, length delimited. Does not implicitly {@link proto.TeamCreateReq.verify|verify} messages.
         * @param message TeamCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamCreateReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamCreateReq;

        /**
         * Decodes a TeamCreateReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamCreateReq;

        /**
         * Verifies a TeamCreateReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamCreateReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamCreateReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamCreateReq;

        /**
         * Creates a plain object from a TeamCreateReq message. Also converts values to other types if specified.
         * @param message TeamCreateReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamCreateReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamCreateReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamCreateReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamCreateResp. */
    interface ITeamCreateResp {

        /** TeamCreateResp code */
        code?: (proto.ErrorCode|null);

        /** TeamCreateResp team */
        team?: (proto.ITeamInfo|null);
    }

    /** Represents a TeamCreateResp. */
    class TeamCreateResp implements ITeamCreateResp {

        /**
         * Constructs a new TeamCreateResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamCreateResp);

        /** TeamCreateResp code. */
        public code: proto.ErrorCode;

        /** TeamCreateResp team. */
        public team?: (proto.ITeamInfo|null);

        /**
         * Creates a new TeamCreateResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamCreateResp instance
         */
        public static create(properties?: proto.ITeamCreateResp): proto.TeamCreateResp;

        /**
         * Encodes the specified TeamCreateResp message. Does not implicitly {@link proto.TeamCreateResp.verify|verify} messages.
         * @param message TeamCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamCreateResp message, length delimited. Does not implicitly {@link proto.TeamCreateResp.verify|verify} messages.
         * @param message TeamCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamCreateResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamCreateResp;

        /**
         * Decodes a TeamCreateResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamCreateResp;

        /**
         * Verifies a TeamCreateResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamCreateResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamCreateResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamCreateResp;

        /**
         * Creates a plain object from a TeamCreateResp message. Also converts values to other types if specified.
         * @param message TeamCreateResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamCreateResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamCreateResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamCreateResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamJoinReq. */
    interface ITeamJoinReq {

        /** TeamJoinReq teamId */
        teamId?: (number|Long|null);
    }

    /** Represents a TeamJoinReq. */
    class TeamJoinReq implements ITeamJoinReq {

        /**
         * Constructs a new TeamJoinReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamJoinReq);

        /** TeamJoinReq teamId. */
        public teamId: (number|Long);

        /**
         * Creates a new TeamJoinReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamJoinReq instance
         */
        public static create(properties?: proto.ITeamJoinReq): proto.TeamJoinReq;

        /**
         * Encodes the specified TeamJoinReq message. Does not implicitly {@link proto.TeamJoinReq.verify|verify} messages.
         * @param message TeamJoinReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamJoinReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamJoinReq message, length delimited. Does not implicitly {@link proto.TeamJoinReq.verify|verify} messages.
         * @param message TeamJoinReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamJoinReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamJoinReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamJoinReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamJoinReq;

        /**
         * Decodes a TeamJoinReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamJoinReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamJoinReq;

        /**
         * Verifies a TeamJoinReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamJoinReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamJoinReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamJoinReq;

        /**
         * Creates a plain object from a TeamJoinReq message. Also converts values to other types if specified.
         * @param message TeamJoinReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamJoinReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamJoinReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamJoinReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamJoinResp. */
    interface ITeamJoinResp {

        /** TeamJoinResp code */
        code?: (proto.ErrorCode|null);

        /** TeamJoinResp team */
        team?: (proto.ITeamInfo|null);
    }

    /** Represents a TeamJoinResp. */
    class TeamJoinResp implements ITeamJoinResp {

        /**
         * Constructs a new TeamJoinResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamJoinResp);

        /** TeamJoinResp code. */
        public code: proto.ErrorCode;

        /** TeamJoinResp team. */
        public team?: (proto.ITeamInfo|null);

        /**
         * Creates a new TeamJoinResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamJoinResp instance
         */
        public static create(properties?: proto.ITeamJoinResp): proto.TeamJoinResp;

        /**
         * Encodes the specified TeamJoinResp message. Does not implicitly {@link proto.TeamJoinResp.verify|verify} messages.
         * @param message TeamJoinResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamJoinResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamJoinResp message, length delimited. Does not implicitly {@link proto.TeamJoinResp.verify|verify} messages.
         * @param message TeamJoinResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamJoinResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamJoinResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamJoinResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamJoinResp;

        /**
         * Decodes a TeamJoinResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamJoinResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamJoinResp;

        /**
         * Verifies a TeamJoinResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamJoinResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamJoinResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamJoinResp;

        /**
         * Creates a plain object from a TeamJoinResp message. Also converts values to other types if specified.
         * @param message TeamJoinResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamJoinResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamJoinResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamJoinResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamLeaveReq. */
    interface ITeamLeaveReq {
    }

    /** Represents a TeamLeaveReq. */
    class TeamLeaveReq implements ITeamLeaveReq {

        /**
         * Constructs a new TeamLeaveReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamLeaveReq);

        /**
         * Creates a new TeamLeaveReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamLeaveReq instance
         */
        public static create(properties?: proto.ITeamLeaveReq): proto.TeamLeaveReq;

        /**
         * Encodes the specified TeamLeaveReq message. Does not implicitly {@link proto.TeamLeaveReq.verify|verify} messages.
         * @param message TeamLeaveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamLeaveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamLeaveReq message, length delimited. Does not implicitly {@link proto.TeamLeaveReq.verify|verify} messages.
         * @param message TeamLeaveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamLeaveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamLeaveReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamLeaveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamLeaveReq;

        /**
         * Decodes a TeamLeaveReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamLeaveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamLeaveReq;

        /**
         * Verifies a TeamLeaveReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamLeaveReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamLeaveReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamLeaveReq;

        /**
         * Creates a plain object from a TeamLeaveReq message. Also converts values to other types if specified.
         * @param message TeamLeaveReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamLeaveReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamLeaveReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamLeaveReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamLeaveResp. */
    interface ITeamLeaveResp {

        /** TeamLeaveResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a TeamLeaveResp. */
    class TeamLeaveResp implements ITeamLeaveResp {

        /**
         * Constructs a new TeamLeaveResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamLeaveResp);

        /** TeamLeaveResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new TeamLeaveResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamLeaveResp instance
         */
        public static create(properties?: proto.ITeamLeaveResp): proto.TeamLeaveResp;

        /**
         * Encodes the specified TeamLeaveResp message. Does not implicitly {@link proto.TeamLeaveResp.verify|verify} messages.
         * @param message TeamLeaveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamLeaveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamLeaveResp message, length delimited. Does not implicitly {@link proto.TeamLeaveResp.verify|verify} messages.
         * @param message TeamLeaveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamLeaveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamLeaveResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamLeaveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamLeaveResp;

        /**
         * Decodes a TeamLeaveResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamLeaveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamLeaveResp;

        /**
         * Verifies a TeamLeaveResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamLeaveResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamLeaveResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamLeaveResp;

        /**
         * Creates a plain object from a TeamLeaveResp message. Also converts values to other types if specified.
         * @param message TeamLeaveResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamLeaveResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamLeaveResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamLeaveResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamKickReq. */
    interface ITeamKickReq {

        /** TeamKickReq targetRoleId */
        targetRoleId?: (number|Long|null);
    }

    /** Represents a TeamKickReq. */
    class TeamKickReq implements ITeamKickReq {

        /**
         * Constructs a new TeamKickReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamKickReq);

        /** TeamKickReq targetRoleId. */
        public targetRoleId: (number|Long);

        /**
         * Creates a new TeamKickReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamKickReq instance
         */
        public static create(properties?: proto.ITeamKickReq): proto.TeamKickReq;

        /**
         * Encodes the specified TeamKickReq message. Does not implicitly {@link proto.TeamKickReq.verify|verify} messages.
         * @param message TeamKickReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamKickReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamKickReq message, length delimited. Does not implicitly {@link proto.TeamKickReq.verify|verify} messages.
         * @param message TeamKickReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamKickReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamKickReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamKickReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamKickReq;

        /**
         * Decodes a TeamKickReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamKickReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamKickReq;

        /**
         * Verifies a TeamKickReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamKickReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamKickReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamKickReq;

        /**
         * Creates a plain object from a TeamKickReq message. Also converts values to other types if specified.
         * @param message TeamKickReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamKickReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamKickReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamKickReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamKickResp. */
    interface ITeamKickResp {

        /** TeamKickResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a TeamKickResp. */
    class TeamKickResp implements ITeamKickResp {

        /**
         * Constructs a new TeamKickResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamKickResp);

        /** TeamKickResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new TeamKickResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamKickResp instance
         */
        public static create(properties?: proto.ITeamKickResp): proto.TeamKickResp;

        /**
         * Encodes the specified TeamKickResp message. Does not implicitly {@link proto.TeamKickResp.verify|verify} messages.
         * @param message TeamKickResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamKickResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamKickResp message, length delimited. Does not implicitly {@link proto.TeamKickResp.verify|verify} messages.
         * @param message TeamKickResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamKickResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamKickResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamKickResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamKickResp;

        /**
         * Decodes a TeamKickResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamKickResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamKickResp;

        /**
         * Verifies a TeamKickResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamKickResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamKickResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamKickResp;

        /**
         * Creates a plain object from a TeamKickResp message. Also converts values to other types if specified.
         * @param message TeamKickResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamKickResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamKickResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamKickResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamTransferLeaderReq. */
    interface ITeamTransferLeaderReq {

        /** TeamTransferLeaderReq targetRoleId */
        targetRoleId?: (number|Long|null);
    }

    /** Represents a TeamTransferLeaderReq. */
    class TeamTransferLeaderReq implements ITeamTransferLeaderReq {

        /**
         * Constructs a new TeamTransferLeaderReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamTransferLeaderReq);

        /** TeamTransferLeaderReq targetRoleId. */
        public targetRoleId: (number|Long);

        /**
         * Creates a new TeamTransferLeaderReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamTransferLeaderReq instance
         */
        public static create(properties?: proto.ITeamTransferLeaderReq): proto.TeamTransferLeaderReq;

        /**
         * Encodes the specified TeamTransferLeaderReq message. Does not implicitly {@link proto.TeamTransferLeaderReq.verify|verify} messages.
         * @param message TeamTransferLeaderReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamTransferLeaderReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamTransferLeaderReq message, length delimited. Does not implicitly {@link proto.TeamTransferLeaderReq.verify|verify} messages.
         * @param message TeamTransferLeaderReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamTransferLeaderReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamTransferLeaderReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamTransferLeaderReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamTransferLeaderReq;

        /**
         * Decodes a TeamTransferLeaderReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamTransferLeaderReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamTransferLeaderReq;

        /**
         * Verifies a TeamTransferLeaderReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamTransferLeaderReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamTransferLeaderReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamTransferLeaderReq;

        /**
         * Creates a plain object from a TeamTransferLeaderReq message. Also converts values to other types if specified.
         * @param message TeamTransferLeaderReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamTransferLeaderReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamTransferLeaderReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamTransferLeaderReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamTransferLeaderResp. */
    interface ITeamTransferLeaderResp {

        /** TeamTransferLeaderResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a TeamTransferLeaderResp. */
    class TeamTransferLeaderResp implements ITeamTransferLeaderResp {

        /**
         * Constructs a new TeamTransferLeaderResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamTransferLeaderResp);

        /** TeamTransferLeaderResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new TeamTransferLeaderResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamTransferLeaderResp instance
         */
        public static create(properties?: proto.ITeamTransferLeaderResp): proto.TeamTransferLeaderResp;

        /**
         * Encodes the specified TeamTransferLeaderResp message. Does not implicitly {@link proto.TeamTransferLeaderResp.verify|verify} messages.
         * @param message TeamTransferLeaderResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamTransferLeaderResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamTransferLeaderResp message, length delimited. Does not implicitly {@link proto.TeamTransferLeaderResp.verify|verify} messages.
         * @param message TeamTransferLeaderResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamTransferLeaderResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamTransferLeaderResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamTransferLeaderResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamTransferLeaderResp;

        /**
         * Decodes a TeamTransferLeaderResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamTransferLeaderResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamTransferLeaderResp;

        /**
         * Verifies a TeamTransferLeaderResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamTransferLeaderResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamTransferLeaderResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamTransferLeaderResp;

        /**
         * Creates a plain object from a TeamTransferLeaderResp message. Also converts values to other types if specified.
         * @param message TeamTransferLeaderResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamTransferLeaderResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamTransferLeaderResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamTransferLeaderResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamInviteReq. */
    interface ITeamInviteReq {

        /** TeamInviteReq targetRoleId */
        targetRoleId?: (number|Long|null);

        /** TeamInviteReq targetSectorId */
        targetSectorId?: (number|null);
    }

    /** Represents a TeamInviteReq. */
    class TeamInviteReq implements ITeamInviteReq {

        /**
         * Constructs a new TeamInviteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamInviteReq);

        /** TeamInviteReq targetRoleId. */
        public targetRoleId: (number|Long);

        /** TeamInviteReq targetSectorId. */
        public targetSectorId: number;

        /**
         * Creates a new TeamInviteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamInviteReq instance
         */
        public static create(properties?: proto.ITeamInviteReq): proto.TeamInviteReq;

        /**
         * Encodes the specified TeamInviteReq message. Does not implicitly {@link proto.TeamInviteReq.verify|verify} messages.
         * @param message TeamInviteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamInviteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamInviteReq message, length delimited. Does not implicitly {@link proto.TeamInviteReq.verify|verify} messages.
         * @param message TeamInviteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamInviteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamInviteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamInviteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamInviteReq;

        /**
         * Decodes a TeamInviteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamInviteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamInviteReq;

        /**
         * Verifies a TeamInviteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamInviteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamInviteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamInviteReq;

        /**
         * Creates a plain object from a TeamInviteReq message. Also converts values to other types if specified.
         * @param message TeamInviteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamInviteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamInviteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamInviteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamInviteResp. */
    interface ITeamInviteResp {

        /** TeamInviteResp code */
        code?: (proto.ErrorCode|null);
    }

    /** Represents a TeamInviteResp. */
    class TeamInviteResp implements ITeamInviteResp {

        /**
         * Constructs a new TeamInviteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamInviteResp);

        /** TeamInviteResp code. */
        public code: proto.ErrorCode;

        /**
         * Creates a new TeamInviteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamInviteResp instance
         */
        public static create(properties?: proto.ITeamInviteResp): proto.TeamInviteResp;

        /**
         * Encodes the specified TeamInviteResp message. Does not implicitly {@link proto.TeamInviteResp.verify|verify} messages.
         * @param message TeamInviteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamInviteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamInviteResp message, length delimited. Does not implicitly {@link proto.TeamInviteResp.verify|verify} messages.
         * @param message TeamInviteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamInviteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamInviteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamInviteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamInviteResp;

        /**
         * Decodes a TeamInviteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamInviteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamInviteResp;

        /**
         * Verifies a TeamInviteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamInviteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamInviteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamInviteResp;

        /**
         * Creates a plain object from a TeamInviteResp message. Also converts values to other types if specified.
         * @param message TeamInviteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamInviteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamInviteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamInviteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamRespondInviteReq. */
    interface ITeamRespondInviteReq {

        /** TeamRespondInviteReq teamId */
        teamId?: (number|Long|null);

        /** TeamRespondInviteReq accept */
        accept?: (boolean|null);
    }

    /** Represents a TeamRespondInviteReq. */
    class TeamRespondInviteReq implements ITeamRespondInviteReq {

        /**
         * Constructs a new TeamRespondInviteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamRespondInviteReq);

        /** TeamRespondInviteReq teamId. */
        public teamId: (number|Long);

        /** TeamRespondInviteReq accept. */
        public accept: boolean;

        /**
         * Creates a new TeamRespondInviteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamRespondInviteReq instance
         */
        public static create(properties?: proto.ITeamRespondInviteReq): proto.TeamRespondInviteReq;

        /**
         * Encodes the specified TeamRespondInviteReq message. Does not implicitly {@link proto.TeamRespondInviteReq.verify|verify} messages.
         * @param message TeamRespondInviteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamRespondInviteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamRespondInviteReq message, length delimited. Does not implicitly {@link proto.TeamRespondInviteReq.verify|verify} messages.
         * @param message TeamRespondInviteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamRespondInviteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamRespondInviteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamRespondInviteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamRespondInviteReq;

        /**
         * Decodes a TeamRespondInviteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamRespondInviteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamRespondInviteReq;

        /**
         * Verifies a TeamRespondInviteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamRespondInviteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamRespondInviteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamRespondInviteReq;

        /**
         * Creates a plain object from a TeamRespondInviteReq message. Also converts values to other types if specified.
         * @param message TeamRespondInviteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamRespondInviteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamRespondInviteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamRespondInviteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamRespondInviteResp. */
    interface ITeamRespondInviteResp {

        /** TeamRespondInviteResp code */
        code?: (proto.ErrorCode|null);

        /** TeamRespondInviteResp team */
        team?: (proto.ITeamInfo|null);
    }

    /** Represents a TeamRespondInviteResp. */
    class TeamRespondInviteResp implements ITeamRespondInviteResp {

        /**
         * Constructs a new TeamRespondInviteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamRespondInviteResp);

        /** TeamRespondInviteResp code. */
        public code: proto.ErrorCode;

        /** TeamRespondInviteResp team. */
        public team?: (proto.ITeamInfo|null);

        /**
         * Creates a new TeamRespondInviteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamRespondInviteResp instance
         */
        public static create(properties?: proto.ITeamRespondInviteResp): proto.TeamRespondInviteResp;

        /**
         * Encodes the specified TeamRespondInviteResp message. Does not implicitly {@link proto.TeamRespondInviteResp.verify|verify} messages.
         * @param message TeamRespondInviteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamRespondInviteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamRespondInviteResp message, length delimited. Does not implicitly {@link proto.TeamRespondInviteResp.verify|verify} messages.
         * @param message TeamRespondInviteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamRespondInviteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamRespondInviteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamRespondInviteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamRespondInviteResp;

        /**
         * Decodes a TeamRespondInviteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamRespondInviteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamRespondInviteResp;

        /**
         * Verifies a TeamRespondInviteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamRespondInviteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamRespondInviteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamRespondInviteResp;

        /**
         * Creates a plain object from a TeamRespondInviteResp message. Also converts values to other types if specified.
         * @param message TeamRespondInviteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamRespondInviteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamRespondInviteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamRespondInviteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamUpdatePush. */
    interface ITeamUpdatePush {

        /** TeamUpdatePush inTeam */
        inTeam?: (boolean|null);

        /** TeamUpdatePush team */
        team?: (proto.ITeamInfo|null);

        /** TeamUpdatePush reason */
        reason?: (string|null);
    }

    /** Represents a TeamUpdatePush. */
    class TeamUpdatePush implements ITeamUpdatePush {

        /**
         * Constructs a new TeamUpdatePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamUpdatePush);

        /** TeamUpdatePush inTeam. */
        public inTeam: boolean;

        /** TeamUpdatePush team. */
        public team?: (proto.ITeamInfo|null);

        /** TeamUpdatePush reason. */
        public reason: string;

        /**
         * Creates a new TeamUpdatePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamUpdatePush instance
         */
        public static create(properties?: proto.ITeamUpdatePush): proto.TeamUpdatePush;

        /**
         * Encodes the specified TeamUpdatePush message. Does not implicitly {@link proto.TeamUpdatePush.verify|verify} messages.
         * @param message TeamUpdatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamUpdatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamUpdatePush message, length delimited. Does not implicitly {@link proto.TeamUpdatePush.verify|verify} messages.
         * @param message TeamUpdatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamUpdatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamUpdatePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamUpdatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamUpdatePush;

        /**
         * Decodes a TeamUpdatePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamUpdatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamUpdatePush;

        /**
         * Verifies a TeamUpdatePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamUpdatePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamUpdatePush
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamUpdatePush;

        /**
         * Creates a plain object from a TeamUpdatePush message. Also converts values to other types if specified.
         * @param message TeamUpdatePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamUpdatePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamUpdatePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamUpdatePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamInvitePush. */
    interface ITeamInvitePush {

        /** TeamInvitePush teamId */
        teamId?: (number|Long|null);

        /** TeamInvitePush teamName */
        teamName?: (string|null);

        /** TeamInvitePush inviterRoleId */
        inviterRoleId?: (number|Long|null);

        /** TeamInvitePush inviterSectorId */
        inviterSectorId?: (number|null);

        /** TeamInvitePush inviterName */
        inviterName?: (string|null);
    }

    /** Represents a TeamInvitePush. */
    class TeamInvitePush implements ITeamInvitePush {

        /**
         * Constructs a new TeamInvitePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamInvitePush);

        /** TeamInvitePush teamId. */
        public teamId: (number|Long);

        /** TeamInvitePush teamName. */
        public teamName: string;

        /** TeamInvitePush inviterRoleId. */
        public inviterRoleId: (number|Long);

        /** TeamInvitePush inviterSectorId. */
        public inviterSectorId: number;

        /** TeamInvitePush inviterName. */
        public inviterName: string;

        /**
         * Creates a new TeamInvitePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamInvitePush instance
         */
        public static create(properties?: proto.ITeamInvitePush): proto.TeamInvitePush;

        /**
         * Encodes the specified TeamInvitePush message. Does not implicitly {@link proto.TeamInvitePush.verify|verify} messages.
         * @param message TeamInvitePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamInvitePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamInvitePush message, length delimited. Does not implicitly {@link proto.TeamInvitePush.verify|verify} messages.
         * @param message TeamInvitePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamInvitePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamInvitePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamInvitePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamInvitePush;

        /**
         * Decodes a TeamInvitePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamInvitePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamInvitePush;

        /**
         * Verifies a TeamInvitePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamInvitePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamInvitePush
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamInvitePush;

        /**
         * Creates a plain object from a TeamInvitePush message. Also converts values to other types if specified.
         * @param message TeamInvitePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamInvitePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamInvitePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamInvitePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamMemberInfo. */
    interface ITeamMemberInfo {

        /** TeamMemberInfo roleId */
        roleId?: (number|Long|null);

        /** TeamMemberInfo sectorId */
        sectorId?: (number|null);

        /** TeamMemberInfo nickname */
        nickname?: (string|null);

        /** TeamMemberInfo heroId */
        heroId?: (number|null);

        /** TeamMemberInfo level */
        level?: (number|null);

        /** TeamMemberInfo power */
        power?: (number|null);

        /** TeamMemberInfo mapId */
        mapId?: (number|null);

        /** TeamMemberInfo online */
        online?: (boolean|null);

        /** TeamMemberInfo lineId */
        lineId?: (number|null);
    }

    /** Represents a TeamMemberInfo. */
    class TeamMemberInfo implements ITeamMemberInfo {

        /**
         * Constructs a new TeamMemberInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamMemberInfo);

        /** TeamMemberInfo roleId. */
        public roleId: (number|Long);

        /** TeamMemberInfo sectorId. */
        public sectorId: number;

        /** TeamMemberInfo nickname. */
        public nickname: string;

        /** TeamMemberInfo heroId. */
        public heroId: number;

        /** TeamMemberInfo level. */
        public level: number;

        /** TeamMemberInfo power. */
        public power: number;

        /** TeamMemberInfo mapId. */
        public mapId: number;

        /** TeamMemberInfo online. */
        public online: boolean;

        /** TeamMemberInfo lineId. */
        public lineId: number;

        /**
         * Creates a new TeamMemberInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamMemberInfo instance
         */
        public static create(properties?: proto.ITeamMemberInfo): proto.TeamMemberInfo;

        /**
         * Encodes the specified TeamMemberInfo message. Does not implicitly {@link proto.TeamMemberInfo.verify|verify} messages.
         * @param message TeamMemberInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamMemberInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamMemberInfo message, length delimited. Does not implicitly {@link proto.TeamMemberInfo.verify|verify} messages.
         * @param message TeamMemberInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamMemberInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamMemberInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamMemberInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamMemberInfo;

        /**
         * Decodes a TeamMemberInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamMemberInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamMemberInfo;

        /**
         * Verifies a TeamMemberInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamMemberInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamMemberInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamMemberInfo;

        /**
         * Creates a plain object from a TeamMemberInfo message. Also converts values to other types if specified.
         * @param message TeamMemberInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamMemberInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamMemberInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamMemberInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a TeamInfo. */
    interface ITeamInfo {

        /** TeamInfo teamId */
        teamId?: (number|Long|null);

        /** TeamInfo teamName */
        teamName?: (string|null);

        /** TeamInfo leaderRoleId */
        leaderRoleId?: (number|Long|null);

        /** TeamInfo goalMapId */
        goalMapId?: (number|null);

        /** TeamInfo maxMembers */
        maxMembers?: (number|null);

        /** TeamInfo members */
        members?: (proto.ITeamMemberInfo[]|null);
    }

    /** Represents a TeamInfo. */
    class TeamInfo implements ITeamInfo {

        /**
         * Constructs a new TeamInfo.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ITeamInfo);

        /** TeamInfo teamId. */
        public teamId: (number|Long);

        /** TeamInfo teamName. */
        public teamName: string;

        /** TeamInfo leaderRoleId. */
        public leaderRoleId: (number|Long);

        /** TeamInfo goalMapId. */
        public goalMapId: number;

        /** TeamInfo maxMembers. */
        public maxMembers: number;

        /** TeamInfo members. */
        public members: proto.ITeamMemberInfo[];

        /**
         * Creates a new TeamInfo instance using the specified properties.
         * @param [properties] Properties to set
         * @returns TeamInfo instance
         */
        public static create(properties?: proto.ITeamInfo): proto.TeamInfo;

        /**
         * Encodes the specified TeamInfo message. Does not implicitly {@link proto.TeamInfo.verify|verify} messages.
         * @param message TeamInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ITeamInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified TeamInfo message, length delimited. Does not implicitly {@link proto.TeamInfo.verify|verify} messages.
         * @param message TeamInfo message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ITeamInfo, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a TeamInfo message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns TeamInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.TeamInfo;

        /**
         * Decodes a TeamInfo message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns TeamInfo
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.TeamInfo;

        /**
         * Verifies a TeamInfo message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a TeamInfo message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns TeamInfo
         */
        public static fromObject(object: { [k: string]: any }): proto.TeamInfo;

        /**
         * Creates a plain object from a TeamInfo message. Also converts values to other types if specified.
         * @param message TeamInfo
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.TeamInfo, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this TeamInfo to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for TeamInfo
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }
}
